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
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;

public class RoleSteps {

    @Autowired private TestRestTemplate restTemplate;
    @Autowired private ScenarioContext ctx;
    @Autowired private ObjectMapper objectMapper;

    @When("the admin requests the role list")
    public void requestRoleList() {
        HttpHeaders headers = new HttpHeaders();
        if (ctx.getAccessToken() != null) {
            headers.setBearerAuth(ctx.getAccessToken());
        }
        ctx.setLastResponse(restTemplate.exchange(
                "/api/v1/roles", HttpMethod.GET, new HttpEntity<>(headers), String.class));
    }

    @When("the admin creates a role {string}")
    public void adminCreatesRole(String roleName) {
        String body = "{\"role_name\":\"%s\"}".formatted(roleName);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(ctx.getAccessToken());
        ctx.setLastResponse(restTemplate.postForEntity(
                "/api/v1/roles", new HttpEntity<>(body, headers), String.class));
    }

    @When("an unauthenticated user requests the role list")
    public void unauthRequestsRoleList() {
        ctx.setLastResponse(restTemplate.getForEntity("/api/v1/roles", String.class));
    }

    @Then("the response contains a list of roles")
    public void responseContainsRoleList() throws Exception {
        JsonNode root = objectMapper.readTree(ctx.getLastResponse().getBody());
        assertThat(root.path("data").path("content").isArray()).isTrue();
    }

    @Then("the response body contains role name {string}")
    public void responseBodyContainsRoleName(String roleName) throws Exception {
        JsonNode root = objectMapper.readTree(ctx.getLastResponse().getBody());
        assertThat(root.path("data").path("role_name").asText()).isEqualTo(roleName);
    }
}
