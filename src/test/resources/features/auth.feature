Feature: Authentication

  Scenario: Successful login with valid credentials
    Given a registered and enabled user "bdd_auth1@test.com" with password "Password1@"
    When the user logs in with email "bdd_auth1@test.com" and password "Password1@"
    Then the response status is 200
    And the response contains an access token

  Scenario: Failed login with wrong password
    Given a registered and enabled user "bdd_auth2@test.com" with password "Password1@"
    When the user logs in with email "bdd_auth2@test.com" and password "WrongPass1@"
    Then the response status is 401

  Scenario: Logout invalidates the token
    Given a registered and enabled user "bdd_logout@test.com" with password "Password1@"
    And the user is logged in with email "bdd_logout@test.com" and password "Password1@"
    When the user logs out
    Then the response status is 200

  Scenario: Successful registration
    When a user registers:
      | first_name | last_name | username    | email                | password   | confirm_password |
      | Test       | User      | bdd_new_reg | bdd_new_reg@test.com | Password1@ | Password1@       |
    Then the response status is 201

  Scenario: Registration with duplicate email fails
    Given a registered and enabled user "bdd_dup@test.com" with password "Password1@"
    When a user registers:
      | first_name | last_name | username    | email            | password   | confirm_password |
      | Test       | User      | bdd_dup_reg | bdd_dup@test.com | Password1@ | Password1@       |
    Then the response status is 400

  Scenario: Access protected endpoint without token returns 401
    When an unauthenticated user accesses their profile
    Then the response status is 401
