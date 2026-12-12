Feature: Categories

  Scenario: List categories without authentication
    When the client requests the category list
    Then the response status is 200
    And the response contains a list of categories

  Scenario: Get a category by id
    Given a seeded category "BDD ElecCat"
    When the client requests that category by id
    Then the response status is 200
    And the response body contains category name "BDD ElecCat"

  Scenario: Admin creates a category
    Given a registered and enabled admin user "bdd_cat_admin@test.com" with password "Password1@"
    And the user is logged in with email "bdd_cat_admin@test.com" and password "Password1@"
    When the admin creates a category "BDD NewCat"
    Then the response status is 201
    And the response body contains category name "BDD NewCat"

  Scenario: Unauthenticated user cannot create a category
    When an unauthenticated user creates a category "BDD UnAuthCat"
    Then the response status is 401

  Scenario: Admin updates a category
    Given a registered and enabled admin user "bdd_cat_upd_admin@test.com" with password "Password1@"
    And a seeded category "BDD UpdCat"
    And the user is logged in with email "bdd_cat_upd_admin@test.com" and password "Password1@"
    When the admin updates that category to "BDD UpdCatRenamed"
    Then the response status is 200
    And the response body contains category name "BDD UpdCatRenamed"

  Scenario: Admin deletes a category
    Given a registered and enabled admin user "bdd_cat_del_admin@test.com" with password "Password1@"
    And a seeded category "BDD DelCat"
    And the user is logged in with email "bdd_cat_del_admin@test.com" and password "Password1@"
    When the admin deletes that category
    Then the response status is 200
