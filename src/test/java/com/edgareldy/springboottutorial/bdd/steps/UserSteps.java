package com.edgareldy.springboottutorial.bdd.steps;

import com.edgareldy.springboottutorial.bdd.ScenarioContext;
import com.edgareldy.springboottutorial.repository.AppUserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;

import static org.assertj.core.api.Assertions.assertThat;

public class UserSteps {

    @Autowired private TestRestTemplate restTemplate;
    @Autowired private ScenarioContext ctx;
    @Autowired private AppUserRepository appUserRepository;
    @Autowired private ObjectMapper objectMapper;

    @When("the admin requests the user list")
    public void requestUserList() {
        HttpHeaders headers = new HttpHeaders();
        if (ctx.getAccessToken() != null) {
            headers.setBearerAuth(ctx.getAccessToken());
        }
        ctx.setLastResponse(restTemplate.exchange(
                "/api/v1/users", HttpMethod.GET, new HttpEntity<>(headers), String.class));
    }

    @When("an unauthenticated user requests the user list")
    public void unauthRequestsUserList() {
        ctx.setLastResponse(restTemplate.getForEntity("/api/v1/users", String.class));
    }

    @When("the admin gets user by username {string}")
    public void adminGetsUserByUsername(String username) {
        Long userId = appUserRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("User not found: " + username))
                .getId();
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(ctx.getAccessToken());
        ctx.setLastResponse(restTemplate.exchange(
                "/api/v1/users/" + userId,
                HttpMethod.GET, new HttpEntity<>(headers), String.class));
    }

    @When("the admin locks user by username {string}")
    public void adminLocksUserByUsername(String username) {
        Long userId = appUserRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("User not found: " + username))
                .getId();
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(ctx.getAccessToken());
        ctx.setLastResponse(restTemplate.exchange(
                "/api/v1/users/" + userId + "/lock",
                HttpMethod.PATCH, new HttpEntity<>(headers), String.class));
    }

    @Then("the response contains a list of users")
    public void responseContainsUserList() throws Exception {
        JsonNode root = objectMapper.readTree(ctx.getLastResponse().getBody());
        assertThat(root.path("data").path("content").isArray()).isTrue();
    }
}
