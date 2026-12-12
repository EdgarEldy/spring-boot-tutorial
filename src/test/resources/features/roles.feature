Feature: Roles

  Scenario: Admin lists roles
    Given a registered and enabled admin user "bdd_role_admin@test.com" with password "Password1@"
    And the user is logged in with email "bdd_role_admin@test.com" and password "Password1@"
    When the admin requests the role list
    Then the response status is 200
    And the response contains a list of roles

  Scenario: Admin creates a role
    Given a registered and enabled admin user "bdd_role_admin2@test.com" with password "Password1@"
    And the user is logged in with email "bdd_role_admin2@test.com" and password "Password1@"
    When the admin creates a role "BDD_ROLE"
    Then the response status is 201
    And the response body contains role name "BDD_ROLE"

  Scenario: Unauthenticated user cannot list roles
    When an unauthenticated user requests the role list
    Then the response status is 401

  Scenario: Non-admin user cannot list roles
    Given a registered and enabled user "bdd_role_user@test.com" with password "Password1@"
    And the user is logged in with email "bdd_role_user@test.com" and password "Password1@"
    When the admin requests the role list
    Then the response status is 403
