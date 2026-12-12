Feature: Products

  Scenario: List all products
    When the client requests the product list
    Then the response status is 200
    And the response contains a list of products

  Scenario: Get a product by id
    Given a seeded product "BDD Prod" in category "BDD Cat"
    When the client requests that product by id
    Then the response status is 200
    And the response body contains product name "BDD Prod"

  Scenario: Admin creates a product
    Given a registered and enabled admin user "bdd_admin@test.com" with password "Password1@"
    And the user is logged in with email "bdd_admin@test.com" and password "Password1@"
    And a category "BDD Cat2" exists
    When the admin creates a product "BDD NewProd" with price "149.99" in that category
    Then the response status is 201
    And the response body contains product name "BDD NewProd"

  Scenario: Get a non-existent product returns 404
    When the client requests a product with id 999999
    Then the response status is 404

  Scenario: Unauthenticated user cannot create a product
    Given a category "BDD Cat401" exists
    When the admin creates a product "BDD Unauth" with price "50.00" in that category
    Then the response status is 401

  Scenario: Non-admin user cannot create a product
    Given a registered and enabled user "bdd_prod_user@test.com" with password "Password1@"
    And the user is logged in with email "bdd_prod_user@test.com" and password "Password1@"
    And a category "BDD Cat403" exists
    When the admin creates a product "BDD Forbidden" with price "50.00" in that category
    Then the response status is 403
