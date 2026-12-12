Feature: Orders

  Scenario: Authenticated user lists their orders
    Given a registered and enabled user "bdd_ord_user@test.com" with password "Password1@"
    And the user is logged in with email "bdd_ord_user@test.com" and password "Password1@"
    When the user requests their orders
    Then the response status is 200
    And the response contains a list of orders

  Scenario: Unauthenticated user cannot list orders
    When an unauthenticated user requests orders
    Then the response status is 401

  Scenario: Admin updates order status to CONFIRMED
    Given a registered and enabled user "bdd_ord_cust@test.com" with password "Password1@"
    And a seeded product "BDD OrdProd" in category "BDD OrdCat" with stock 5
    And the user is logged in with email "bdd_ord_cust@test.com" and password "Password1@"
    And the user adds 1 units to the cart
    And the user places an order
    Given a registered and enabled admin user "bdd_ord_admin@test.com" with password "Password1@"
    And the user is logged in with email "bdd_ord_admin@test.com" and password "Password1@"
    When the admin updates the order status to "CONFIRMED"
    Then the response status is 200
    And the order status is "CONFIRMED"
