package com.edgareldy.springboottutorial.bdd.steps;

import com.edgareldy.springboottutorial.bdd.ScenarioContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

public class AuthSteps {

    @Autowired private TestRestTemplate restTemplate;
    @Autowired private ScenarioContext ctx;
    @Autowired private ObjectMapper objectMapper;

    @When("the user logs in with email {string} and password {string}")
    public void loginUser(String email, String password) throws Exception {
        String body = """
                {"email":"%s","password":"%s"}
                """.formatted(email, password).trim();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response = restTemplate.postForEntity(
                "/api/v1/auth/login", new HttpEntity<>(body, headers), String.class);
        ctx.setLastResponse(response);
        if (response.getStatusCode().is2xxSuccessful()) {
            JsonNode root = objectMapper.readTree(response.getBody());
            ctx.setAccessToken(root.path("data").path("access_token").asText());
        }
    }

    @When("the user logs out")
    public void logoutUser() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(ctx.getAccessToken());
        ResponseEntity<String> response = restTemplate.postForEntity(
                "/api/v1/auth/logout", new HttpEntity<>(null, headers), String.class);
        ctx.setLastResponse(response);
    }

    @Then("the response contains an access token")
    public void responseContainsAccessToken() throws Exception {
        JsonNode root = objectMapper.readTree(ctx.getLastResponse().getBody());
        assertThat(root.path("data").path("access_token").asText()).isNotBlank();
    }

    @When("a user registers with email {string} and password {string}")
    public void registerUser(String email, String password) {
        String username = email.split("@")[0];
        String body = """
                {"first_name":"Test","last_name":"User","username":"%s","email":"%s","password":"%s","confirm_password":"%s"}
                """.formatted(username, email, password, password).trim();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ctx.setLastResponse(restTemplate.postForEntity(
                "/api/v1/auth/register", new HttpEntity<>(body, headers), String.class));
    }

    @When("an unauthenticated user accesses their profile")
    public void unauthAccessesProfile() {
        ctx.setLastResponse(restTemplate.getForEntity("/api/v1/auth/me", String.class));
    }
}
