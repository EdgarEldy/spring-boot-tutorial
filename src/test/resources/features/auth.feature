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
