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
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

public class CustomerSteps {

    @Autowired private TestRestTemplate restTemplate;
    @Autowired private ScenarioContext ctx;
    @Autowired private ObjectMapper objectMapper;

    @When("the admin requests the customer list")
    public void requestCustomerList() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(ctx.getAccessToken());
        ctx.setLastResponse(restTemplate.exchange(
                "/api/v1/customers", HttpMethod.GET, new HttpEntity<>(headers), String.class));
    }

    @When("the admin creates a customer {string} {string} with email {string}")
    public void adminCreatesCustomer(String firstName, String lastName, String email) throws Exception {
        String body = """
                {"first_name":"%s","last_name":"%s","telephone":"+33612345678","email":"%s","address":"123 BDD Street"}
                """.formatted(firstName, lastName, email).trim();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (ctx.getAccessToken() != null) {
            headers.setBearerAuth(ctx.getAccessToken());
        }
        ResponseEntity<String> response = restTemplate.postForEntity(
                "/api/v1/customers", new HttpEntity<>(body, headers), String.class);
        ctx.setLastResponse(response);
        if (response.getStatusCode().is2xxSuccessful()) {
            JsonNode root = objectMapper.readTree(response.getBody());
            ctx.setLastCustomerId(root.path("data").path("id").asLong());
        }
    }

    @When("an unauthenticated user creates a customer with email {string}")
    public void unauthCreatesCustomer(String email) {
        String body = """
                {"first_name":"Test","last_name":"User","telephone":"+33612345678","email":"%s","address":"123 BDD Street"}
                """.formatted(email).trim();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ctx.setLastResponse(restTemplate.postForEntity(
                "/api/v1/customers", new HttpEntity<>(body, headers), String.class));
    }

    @When("the admin requests that customer by id")
    public void requestCustomerById() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(ctx.getAccessToken());
        ctx.setLastResponse(restTemplate.exchange(
                "/api/v1/customers/" + ctx.getLastCustomerId(),
                HttpMethod.GET, new HttpEntity<>(headers), String.class));
    }

    @Then("the response contains a list of customers")
    public void responseContainsCustomerList() throws Exception {
        JsonNode root = objectMapper.readTree(ctx.getLastResponse().getBody());
        assertThat(root.path("data").path("content").isArray()).isTrue();
    }
}
