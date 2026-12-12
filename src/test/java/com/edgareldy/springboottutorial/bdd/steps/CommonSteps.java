package com.edgareldy.springboottutorial.bdd.steps;

import com.edgareldy.springboottutorial.bdd.ScenarioContext;
import com.edgareldy.springboottutorial.entity.Category;
import com.edgareldy.springboottutorial.repository.AppUserRepository;
import com.edgareldy.springboottutorial.repository.CategoryRepository;
import com.edgareldy.springboottutorial.repository.RoleRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

public class CommonSteps {

    @Autowired private TestRestTemplate restTemplate;
    @Autowired private ScenarioContext ctx;
    @Autowired private AppUserRepository appUserRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ObjectMapper objectMapper;

    @Given("a registered and enabled user {string} with password {string}")
    public void registerAndEnableUser(String email, String password) {
        String username = email.split("@")[0];
        String body = """
                {"first_name":"Test","last_name":"User","username":"%s","email":"%s","password":"%s","confirm_password":"%s"}
                """.formatted(username, email, password, password).trim();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        restTemplate.postForEntity("/api/v1/auth/register", new HttpEntity<>(body, headers), String.class);
        appUserRepository.findByUsername(username).ifPresent(u -> {
            u.setEnabled(true);
            appUserRepository.saveAndFlush(u);
        });
    }

    @Given("a registered and enabled admin user {string} with password {string}")
    public void registerAndEnableAdminUser(String email, String password) {
        registerAndEnableUser(email, password);
        String username = email.split("@")[0];
        appUserRepository.findByUsername(username).ifPresent(user ->
            roleRepository.findByRoleNameIgnoreCase("ADMIN").ifPresent(role -> {
                user.getRoles().add(role);
                appUserRepository.saveAndFlush(user);
            })
        );
    }

    @Given("the user is logged in with email {string} and password {string}")
    public void loginUser(String email, String password) throws Exception {
        String body = """
                {"email":"%s","password":"%s"}
                """.formatted(email, password).trim();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response = restTemplate.postForEntity(
                "/api/v1/auth/login", new HttpEntity<>(body, headers), String.class);
        JsonNode root = objectMapper.readTree(response.getBody());
        ctx.setAccessToken(root.path("data").path("access_token").asText());
    }

    @Given("a category {string} exists")
    public void categoryExists(String name) {
        Category category = categoryRepository.save(Category.builder().categoryName(name).build());
        ctx.setLastCategoryId(category.getId());
    }

    @Then("the response status is {int}")
    public void responseStatusIs(int status) {
        assertThat(ctx.getLastResponse().getStatusCode().value()).isEqualTo(status);
    }
}
