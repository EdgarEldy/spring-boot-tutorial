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

public class OrderSteps {

    @Autowired private TestRestTemplate restTemplate;
    @Autowired private ScenarioContext ctx;
    @Autowired private ObjectMapper objectMapper;

    @When("the user requests their orders")
    public void requestOrders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(ctx.getAccessToken());
        ctx.setLastResponse(restTemplate.exchange(
                "/api/v1/orders", HttpMethod.GET, new HttpEntity<>(headers), String.class));
    }

    @When("an unauthenticated user requests orders")
    public void unauthRequestsOrders() {
        ctx.setLastResponse(restTemplate.getForEntity("/api/v1/orders", String.class));
    }

    @When("the admin updates the order status to {string}")
    public void adminUpdatesOrderStatus(String status) {
        String body = "{\"status\":\"%s\"}".formatted(status);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(ctx.getAccessToken());
        ctx.setLastResponse(restTemplate.exchange(
                "/api/v1/orders/" + ctx.getLastOrderId() + "/status",
                HttpMethod.PATCH, new HttpEntity<>(body, headers), String.class));
    }

    @Then("the response contains a list of orders")
    public void responseContainsOrderList() throws Exception {
        JsonNode root = objectMapper.readTree(ctx.getLastResponse().getBody());
        assertThat(root.path("data").path("content").isArray()).isTrue();
    }

    @Then("the order status is {string}")
    public void orderStatusIs(String status) throws Exception {
        JsonNode root = objectMapper.readTree(ctx.getLastResponse().getBody());
        assertThat(root.path("data").path("status").asText()).isEqualTo(status);
    }
}
