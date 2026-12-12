Feature: Permissions

  Scenario: Admin lists permissions
    Given a registered and enabled admin user "bdd_perm_admin@test.com" with password "Password1@"
    And the user is logged in with email "bdd_perm_admin@test.com" and password "Password1@"
    When the admin requests the permission list
    Then the response status is 200
    And the response contains a list of permissions

  Scenario: Admin creates a permission
    Given a registered and enabled admin user "bdd_perm_admin2@test.com" with password "Password1@"
    And the user is logged in with email "bdd_perm_admin2@test.com" and password "Password1@"
    When the admin creates a permission with resource "BDD_RESOURCE" and action "READ"
    Then the response status is 201

  Scenario: Unauthenticated user cannot list permissions
    When an unauthenticated user requests the permission list
    Then the response status is 401

  Scenario: Non-admin user cannot list permissions
    Given a registered and enabled user "bdd_perm_user@test.com" with password "Password1@"
    And the user is logged in with email "bdd_perm_user@test.com" and password "Password1@"
    When the admin requests the permission list
    Then the response status is 403
