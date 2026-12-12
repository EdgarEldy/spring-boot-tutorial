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
    When the admin creates a customer:
      | first_name | last_name | email                 | telephone    | address        |
      | John       | Doe       | bdd_customer@test.com | +33612345678 | 123 BDD Street |
    Then the response status is 201

  Scenario: Unauthenticated user cannot create a customer
    When an unauthenticated user creates a customer:
      | first_name | last_name | email                    | telephone    | address        |
      | Test       | User      | bdd_unauth_cust@test.com | +33612345678 | 123 BDD Street |
    Then the response status is 401

  Scenario: Admin gets a customer by id
    Given a registered and enabled admin user "bdd_cust_admin3@test.com" with password "Password1@"
    And the user is logged in with email "bdd_cust_admin3@test.com" and password "Password1@"
    And the admin creates a customer:
      | first_name | last_name | email                   | telephone    | address        |
      | Jane       | Smith     | bdd_cust_detail@test.com | +33612345678 | 123 BDD Street |
    When the admin requests that customer by id
    Then the response status is 200
