package com.edgareldy.springboottutorial.bdd;

import io.cucumber.java.Before;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

public class BddCleanupHooks {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Before(order = 0)
    public void cleanBddTestData() {
        jdbcTemplate.execute(
            "DELETE FROM order_items WHERE order_id IN " +
            "(SELECT id FROM orders WHERE user_id IN (SELECT id FROM app_users WHERE username LIKE 'bdd_%'))"
        );
        jdbcTemplate.execute(
            "DELETE FROM orders WHERE user_id IN (SELECT id FROM app_users WHERE username LIKE 'bdd_%')"
        );
        jdbcTemplate.execute(
            "DELETE FROM activation_tokens WHERE user_id IN (SELECT id FROM app_users WHERE username LIKE 'bdd_%')"
        );
        jdbcTemplate.execute(
            "DELETE FROM password_reset_tokens WHERE user_id IN (SELECT id FROM app_users WHERE username LIKE 'bdd_%')"
        );
        jdbcTemplate.execute(
            "DELETE FROM blacklisted_tokens WHERE user_id IN (SELECT id FROM app_users WHERE username LIKE 'bdd_%')"
        );
        jdbcTemplate.execute(
            "DELETE FROM refresh_tokens WHERE user_id IN (SELECT id FROM app_users WHERE username LIKE 'bdd_%')"
        );
        jdbcTemplate.execute(
            "DELETE FROM role_user WHERE user_id IN (SELECT id FROM app_users WHERE username LIKE 'bdd_%')"
        );
        jdbcTemplate.execute("DELETE FROM app_users WHERE username LIKE 'bdd_%'");
        jdbcTemplate.execute("DELETE FROM customers WHERE email LIKE 'bdd_%'");
        jdbcTemplate.execute(
            "DELETE FROM role_permission WHERE role_id IN (SELECT id FROM roles WHERE role_name LIKE 'BDD_%')"
        );
        jdbcTemplate.execute("DELETE FROM roles WHERE role_name LIKE 'BDD_%'");
        jdbcTemplate.execute("DELETE FROM permissions WHERE resource LIKE 'BDD_%'");
    }
}
