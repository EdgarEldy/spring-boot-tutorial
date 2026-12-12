Feature: Cart and Checkout

  Scenario: Add to cart, checkout and verify order
    Given a registered and enabled user "bdd_cart@test.com" with password "Password1@"
    And a seeded product "BDD CartProd" in category "BDD CartCat" with stock 10
    And the user is logged in with email "bdd_cart@test.com" and password "Password1@"
    When the user adds 2 units to the cart
    And the user places an order
    Then the response status is 201
    And the order contains product "BDD CartProd"
    And the cart is empty after checkout

  Scenario: User can view their cart
    Given a registered and enabled user "bdd_view_cart@test.com" with password "Password1@"
    And the user is logged in with email "bdd_view_cart@test.com" and password "Password1@"
    When the user views the cart
    Then the response status is 200

  Scenario: Checkout without cart returns 404
    Given a registered and enabled user "bdd_empty_cart@test.com" with password "Password1@"
    And the user is logged in with email "bdd_empty_cart@test.com" and password "Password1@"
    When the user places an order
    Then the response status is 404
