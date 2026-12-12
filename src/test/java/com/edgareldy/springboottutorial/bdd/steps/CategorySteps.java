package com.edgareldy.springboottutorial.bdd.steps;

import com.edgareldy.springboottutorial.bdd.ScenarioContext;
import com.edgareldy.springboottutorial.entity.Category;
import com.edgareldy.springboottutorial.repository.CategoryRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;

public class CategorySteps {

    @Autowired private TestRestTemplate restTemplate;
    @Autowired private ScenarioContext ctx;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ObjectMapper objectMapper;

    @Given("a seeded category {string}")
    public void seedCategory(String name) {
        Category category = categoryRepository.save(Category.builder().categoryName(name).build());
        ctx.setLastCategoryId(category.getId());
    }

    @When("the client requests the category list")
    public void requestCategoryList() {
        ctx.setLastResponse(restTemplate.getForEntity("/api/v1/categories", String.class));
    }

    @When("the client requests that category by id")
    public void requestCategoryById() {
        ctx.setLastResponse(restTemplate.getForEntity(
                "/api/v1/categories/" + ctx.getLastCategoryId(), String.class));
    }

    @When("the admin creates a category {string}")
    public void adminCreatesCategory(String name) {
        String body = "{\"category_name\":\"%s\"}".formatted(name);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (ctx.getAccessToken() != null) {
            headers.setBearerAuth(ctx.getAccessToken());
        }
        ctx.setLastResponse(restTemplate.postForEntity(
                "/api/v1/categories", new HttpEntity<>(body, headers), String.class));
    }

    @When("an unauthenticated user creates a category {string}")
    public void unauthCreatesCategory(String name) {
        String body = "{\"category_name\":\"%s\"}".formatted(name);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ctx.setLastResponse(restTemplate.postForEntity(
                "/api/v1/categories", new HttpEntity<>(body, headers), String.class));
    }

    @When("the admin updates that category to {string}")
    public void adminUpdatesCategory(String newName) {
        String body = "{\"category_name\":\"%s\"}".formatted(newName);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(ctx.getAccessToken());
        ctx.setLastResponse(restTemplate.exchange(
                "/api/v1/categories/" + ctx.getLastCategoryId(),
                HttpMethod.PUT, new HttpEntity<>(body, headers), String.class));
    }

    @When("the admin deletes that category")
    public void adminDeletesCategory() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(ctx.getAccessToken());
        ctx.setLastResponse(restTemplate.exchange(
                "/api/v1/categories/" + ctx.getLastCategoryId(),
                HttpMethod.DELETE, new HttpEntity<>(headers), String.class));
    }

    @Then("the response contains a list of categories")
    public void responseContainsCategoryList() throws Exception {
        JsonNode root = objectMapper.readTree(ctx.getLastResponse().getBody());
        assertThat(root.path("data").path("content").isArray()).isTrue();
    }

    @Then("the response body contains category name {string}")
    public void responseBodyContainsCategoryName(String name) throws Exception {
        JsonNode root = objectMapper.readTree(ctx.getLastResponse().getBody());
        assertThat(root.path("data").path("category_name").asText()).isEqualTo(name);
    }
}
