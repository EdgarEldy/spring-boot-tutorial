Feature: Customers

  Scenario: Admin lists customers
    Given a registered and enabled admin user "bdd_cust_admin@test.com" with password "Password1@"
    And the user is logged in with email "bdd_cust_admin@test.com" and password "Password1@"
    When the admin requests the customer list
    Then the response status is 200
    And the response contains a list of customers

  Scenario: Admin creates a customer
    Given a registered and enabled admin user "bdd_cust_admin2@test.com" with password "Password1@"
    And the user is logged in with email "bdd_cust_admin2@test.com" and password "Password1@"
    When the admin creates a customer "John" "Doe" with email "bdd_customer@test.com"
    Then the response status is 201

  Scenario: Unauthenticated user cannot create a customer
    When an unauthenticated user creates a customer with email "bdd_unauth_cust@test.com"
    Then the response status is 401

  Scenario: Admin gets a customer by id
    Given a registered and enabled admin user "bdd_cust_admin3@test.com" with password "Password1@"
    And the user is logged in with email "bdd_cust_admin3@test.com" and password "Password1@"
    And the admin creates a customer "Jane" "Smith" with email "bdd_cust_detail@test.com"
    When the admin requests that customer by id
    Then the response status is 200
