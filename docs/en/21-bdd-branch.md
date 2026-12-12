# Branch: feature/bdd

This branch adds a Behavior-Driven Development (BDD) test suite using Cucumber 7 that covers
all nine application modules end-to-end against a real PostgreSQL database via Testcontainers.

---

## What you will learn

- How to integrate Cucumber 7 with Spring Boot 3 using `@CucumberContextConfiguration` and `@SpringBootTest`
- How Cucumber DataTables map to `List<Map<String, String>>` for multi-field step parameters
- Why `@ScenarioScope` is the correct scope for sharing state between step definition classes
- How `maven-failsafe-plugin` runs Cucumber scenarios as integration tests on `mvn verify`
- Why `@AutoConfigureTestDatabase(replace = NONE)` is required when Testcontainers provides the datasource

---

## What it delivers

### Infrastructure

**`CucumberIT`** — the JUnit Platform Suite runner. It discovers all feature files under
`classpath:features` and all step definitions under the `bdd` glue package:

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

**`CucumberSpringConfig`** — bridges Cucumber's context with Spring Boot's test context.
Exactly one class in the glue path may carry `@CucumberContextConfiguration`:

```java
@CucumberContextConfiguration
@SpringBootTest(webEnvironment = RANDOM_PORT)
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = NONE)
@Import(BddContainersConfig.class)
public class CucumberSpringConfig {}
```

**`BddContainersConfig`** — starts a dedicated PostgreSQL Testcontainer using
`@ServiceConnection` (Spring Boot 3.1+), which auto-wires the datasource without
a manual `@DynamicPropertySource`:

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

**`ScenarioContext`** — a `@ScenarioScope` Spring bean that holds shared state across step
definition classes within a single scenario. It resets automatically between scenarios:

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

### Feature coverage

| Feature file | Scenarios covered |
|---|---|
| `auth.feature` | Login success/fail, logout, register success/duplicate, 401 on `/me` |
| `products.feature` | List, get by id, admin create (DataTable), 404, 401, 403 |
| `categories.feature` | List, get by id, admin create, 401, update, delete |
| `cart_checkout.feature` | Full checkout flow, view cart, checkout without cart → 404 |
| `orders.feature` | List (user), 401, admin update status to CONFIRMED |
| `customers.feature` | List (admin), create (DataTable), 401, get by id |
| `roles.feature` | List (admin), create, 401, 403 non-admin |
| `permissions.feature` | List (admin), create, 401, 403 non-admin |
| `users.feature` | List (admin), 401, 403, get by id, lock account |

**Total: 41 scenarios.**

---

### Step definitions

**`CommonSteps`** — shared `@Given` steps reused across all features: register and enable a
user, grant the ADMIN role, log in and store the token, seed a category. Setup is done directly
via repositories (no HTTP overhead).

**Module steps** — one class per module, each using `TestRestTemplate` with bearer tokens
from `ScenarioContext`:

| Class | Module |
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

Multi-field creation steps use Cucumber DataTables instead of inline string parameters.
A header row followed by one data row maps to `List<Map<String, String>>`:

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

Steps refactored to use DataTables: `a user registers:`, `the admin creates a customer:`,
`the admin creates a product in that category:`.

---

### Running the BDD suite

```bash
mvn verify
```

Failsafe picks up `CucumberIT` (matches `*IT.java`) during the `integration-test` phase.
The HTML report is written to `target/cucumber-reports/cucumber.html`.

---

## Key decisions

**`@ServiceConnection` over `@DynamicPropertySource`**
Spring Boot 3.1 introduced `@ServiceConnection`, which reads a container's connection details
automatically. It eliminates the boilerplate static `@DynamicPropertySource` method and keeps
`BddContainersConfig` as a plain `@TestConfiguration`.

**`@AutoConfigureTestDatabase(replace = NONE)`**
Without this annotation, Spring Boot's test auto-configuration replaces the Testcontainers
datasource with an in-memory H2 database. Tests would then run against H2 silently, hiding
any PostgreSQL-specific behaviour.

**`List<Map<String, String>>` for horizontal DataTables**
Cucumber's built-in `Map<String, String>` converter expects a two-column vertical table
(one key-value pair per row). A horizontal table (header row + data row with N columns)
requires `List<Map<String, String>>`: each list entry is one data row keyed by the header.

**Separate `BddContainersConfig` from `CucumberSpringConfig`**
Keeping the container bean in its own `@TestConfiguration` class (imported via `@Import`)
makes it straightforward to add other service containers or swap the PostgreSQL version
without touching the Spring-Cucumber wiring class.

**Token stored in `ScenarioContext`, not a field**
Step definitions are Spring beans with singleton scope. If the access token were a field on
a step class, it would leak between scenarios. `@ScenarioScope` guarantees a fresh context —
and therefore a fresh token — for every scenario.

---

## Key files

| File | Purpose |
|---|---|
| `src/test/java/.../bdd/CucumberIT.java` | JUnit Platform Suite runner |
| `src/test/java/.../bdd/CucumberSpringConfig.java` | `@CucumberContextConfiguration` bridge |
| `src/test/java/.../bdd/BddContainersConfig.java` | Testcontainers PostgreSQL bean |
| `src/test/java/.../bdd/ScenarioContext.java` | `@ScenarioScope` state holder |
| `src/test/java/.../bdd/steps/CommonSteps.java` | Shared Given steps (users, categories) |
| `src/test/resources/features/` | 9 feature files, 41 scenarios |
