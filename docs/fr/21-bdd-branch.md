# Branche : feature/bdd

Cette branche ajoute une suite de tests Behavior-Driven Development (BDD) avec Cucumber 7
qui couvre les neuf modules de l'application de bout en bout contre une vraie base PostgreSQL
via Testcontainers.

---

## Ce que vous allez apprendre

- Comment intégrer Cucumber 7 avec Spring Boot 3 via `@CucumberContextConfiguration` et `@SpringBootTest`
- Comment les DataTables Cucumber se mappent vers `List<Map<String, String>>` pour les paramètres multi-champs
- Pourquoi `@ScenarioScope` est le scope correct pour partager l'état entre les classes de step definitions
- Comment `maven-failsafe-plugin` exécute les scénarios Cucumber comme tests d'intégration sur `mvn verify`
- Pourquoi `@AutoConfigureTestDatabase(replace = NONE)` est requis quand Testcontainers fournit la datasource

---

## Ce que cette branche apporte

### Infrastructure

**`CucumberIT`** — le runner JUnit Platform Suite. Il découvre tous les fichiers feature sous
`classpath:features` et toutes les step definitions dans le package glue `bdd` :

```java
@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("features")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME,
        value = "com.edgareldy.springboottutorial.bdd")
@ConfigurationParameter(key = PLUGIN_PROPERTY_NAME,
        value = "html:target/cucumber-reports/cucumber.html")
public class CucumberIT {}
```

**`CucumberSpringConfig`** — fait le pont entre le contexte Cucumber et le contexte de test
Spring Boot. Une seule classe dans le chemin glue peut porter `@CucumberContextConfiguration` :

```java
@CucumberContextConfiguration
@SpringBootTest(webEnvironment = RANDOM_PORT)
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = NONE)
@Import(BddContainersConfig.class)
public class CucumberSpringConfig {}
```

**`BddContainersConfig`** — démarre un Testcontainer PostgreSQL dédié avec `@ServiceConnection`
(Spring Boot 3.1+), qui câble automatiquement la datasource sans `@DynamicPropertySource` manuel :

```java
@TestConfiguration(proxyBeanMethods = false)
public class BddContainersConfig {
    @Bean
    @ServiceConnection
    PostgreSQLContainer<?> postgresContainer() {
        return new PostgreSQLContainer<>("postgres:16-alpine");
    }
}
```

**`ScenarioContext`** — bean Spring `@ScenarioScope` qui maintient l'état partagé entre les
classes de step definitions au sein d'un seul scénario. Se réinitialise automatiquement entre
chaque scénario :

```java
@Component
@ScenarioScope
public class ScenarioContext {
    private ResponseEntity<String> lastResponse;
    private String accessToken;
    private Long lastProductId;
    private Long lastCategoryId;
    private Long lastOrderId;
    private Long lastCustomerId;
    // getters + setters
}
```

---

### Couverture des features

| Fichier feature | Scénarios couverts |
|---|---|
| `auth.feature` | Connexion succès/échec, déconnexion, inscription succès/doublon, 401 sur `/me` |
| `products.feature` | Liste, get par id, création admin (DataTable), 404, 401, 403 |
| `categories.feature` | Liste, get par id, création admin, 401, mise à jour, suppression |
| `cart_checkout.feature` | Flux checkout complet, consultation panier, checkout sans panier → 404 |
| `orders.feature` | Liste (user), 401, mise à jour statut par admin |
| `customers.feature` | Liste (admin), création (DataTable), 401, get par id |
| `roles.feature` | Liste (admin), création, 401, 403 non-admin |
| `permissions.feature` | Liste (admin), création, 401, 403 non-admin |
| `users.feature` | Liste (admin), 401, 403, get par id, verrouillage de compte |

**Total : 41 scénarios.**

---

### Step definitions

**`CommonSteps`** — steps `@Given` partagés réutilisés dans toutes les features : inscrire et
activer un utilisateur, attribuer le rôle ADMIN, se connecter et stocker le token, initialiser
une catégorie. La préparation est faite directement via les repositories (sans surcharge HTTP).

**Steps par module** — une classe par module, utilisant `TestRestTemplate` avec des tokens
bearer issus de `ScenarioContext` :

| Classe | Module |
|---|---|
| `AuthSteps` | `/api/v1/auth` |
| `ProductSteps` | `/api/v1/products` |
| `CategorySteps` | `/api/v1/categories` |
| `CartSteps` | `/api/v1/cart`, `/api/v1/orders` (checkout) |
| `OrderSteps` | `/api/v1/orders` |
| `CustomerSteps` | `/api/v1/customers` |
| `RoleSteps` | `/api/v1/roles` |
| `PermissionSteps` | `/api/v1/permissions` |
| `UserSteps` | `/api/v1/users` |

---

### DataTables

Les steps de création multi-champs utilisent les DataTables Cucumber plutôt que des paramètres
inline. Une ligne d'en-têtes suivie d'une ligne de données se mappe vers `List<Map<String, String>>` :

```gherkin
When the admin creates a customer:
  | first_name | last_name | email                 | telephone    | address        |
  | John       | Doe       | bdd_customer@test.com | +33612345678 | 123 BDD Street |
```

```java
@When("the admin creates a customer:")
public void adminCreatesCustomer(List<Map<String, String>> rows) {
    Map<String, String> data = rows.get(0);
    // data.get("first_name"), data.get("email"), ...
}
```

Steps refactorisés en DataTables : `a user registers:`, `the admin creates a customer:`,
`the admin creates a product in that category:`.

---

### Exécuter la suite BDD

```bash
mvn verify
```

Failsafe détecte `CucumberIT` (correspond au pattern `*IT.java`) lors de la phase
`integration-test`. Le rapport HTML est écrit dans `target/cucumber-reports/cucumber.html`.

---

## Décisions techniques

**`@ServiceConnection` plutôt que `@DynamicPropertySource`**
Spring Boot 3.1 a introduit `@ServiceConnection`, qui lit automatiquement les informations
de connexion d'un container. Cela élimine la méthode statique `@DynamicPropertySource` répétitive
et maintient `BddContainersConfig` comme simple `@TestConfiguration`.

**`@AutoConfigureTestDatabase(replace = NONE)`**
Sans cette annotation, l'auto-configuration de test de Spring Boot remplace la datasource
Testcontainers par une base H2 en mémoire. Les tests s'exécuteraient alors silencieusement
contre H2, masquant tout comportement spécifique à PostgreSQL.

**`List<Map<String, String>>` pour les DataTables horizontales**
Le convertisseur `Map<String, String>` natif de Cucumber attend une table verticale à deux
colonnes (une paire clé-valeur par ligne). Une table horizontale (ligne d'en-têtes + ligne
de données à N colonnes) requiert `List<Map<String, String>>` : chaque entrée de la liste
est une ligne de données indexée par les en-têtes.

**`BddContainersConfig` séparé de `CucumberSpringConfig`**
Garder le bean container dans sa propre classe `@TestConfiguration` (importée via `@Import`)
permet d'ajouter d'autres containers ou de changer la version PostgreSQL sans toucher à la
classe de câblage Spring-Cucumber.

**Token stocké dans `ScenarioContext`, pas dans un champ**
Les step definitions sont des beans Spring avec un scope singleton. Si le token d'accès était
un champ d'une classe de steps, il fuiterait entre les scénarios. Le `@ScenarioScope` garantit
un contexte frais — et donc un token frais — pour chaque scénario.

---

## Fichiers clés

| Fichier | Rôle |
|---|---|
| `src/test/java/.../bdd/CucumberIT.java` | Runner JUnit Platform Suite |
| `src/test/java/.../bdd/CucumberSpringConfig.java` | Bridge `@CucumberContextConfiguration` |
| `src/test/java/.../bdd/BddContainersConfig.java` | Bean Testcontainers PostgreSQL |
| `src/test/java/.../bdd/ScenarioContext.java` | Conteneur d'état `@ScenarioScope` |
| `src/test/java/.../bdd/steps/CommonSteps.java` | Steps Given partagés (users, catégories) |
| `src/test/resources/features/` | 9 fichiers feature, 41 scénarios |
