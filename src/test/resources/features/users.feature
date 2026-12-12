Feature: Users

  Scenario: Admin lists users
    Given a registered and enabled admin user "bdd_usr_admin@test.com" with password "Password1@"
    And the user is logged in with email "bdd_usr_admin@test.com" and password "Password1@"
    When the admin requests the user list
    Then the response status is 200
    And the response contains a list of users

  Scenario: Unauthenticated user cannot list users
    When an unauthenticated user requests the user list
    Then the response status is 401

  Scenario: Non-admin user cannot list users
    Given a registered and enabled user "bdd_usr_regular@test.com" with password "Password1@"
    And the user is logged in with email "bdd_usr_regular@test.com" and password "Password1@"
    When the admin requests the user list
    Then the response status is 403

  Scenario: Admin gets a user by id
    Given a registered and enabled admin user "bdd_usr_admin2@test.com" with password "Password1@"
    And a registered and enabled user "bdd_target_user@test.com" with password "Password1@"
    And the user is logged in with email "bdd_usr_admin2@test.com" and password "Password1@"
    When the admin gets user by username "bdd_target_user"
    Then the response status is 200

  Scenario: Admin locks a user account
    Given a registered and enabled admin user "bdd_usr_admin3@test.com" with password "Password1@"
    And a registered and enabled user "bdd_lock_target@test.com" with password "Password1@"
    And the user is logged in with email "bdd_usr_admin3@test.com" and password "Password1@"
    When the admin locks user by username "bdd_lock_target"
    Then the response status is 200
