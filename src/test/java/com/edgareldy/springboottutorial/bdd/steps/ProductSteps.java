package com.edgareldy.springboottutorial.bdd.steps;

import com.edgareldy.springboottutorial.bdd.ScenarioContext;
import com.edgareldy.springboottutorial.entity.Category;
import com.edgareldy.springboottutorial.entity.Product;
import com.edgareldy.springboottutorial.repository.CategoryRepository;
import com.edgareldy.springboottutorial.repository.ProductRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

public class ProductSteps {

    @Autowired private TestRestTemplate restTemplate;
    @Autowired private ScenarioContext ctx;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private ObjectMapper objectMapper;

    @Given("a seeded product {string} in category {string}")
    public void seedProduct(String name, String categoryName) {
        Category category = categoryRepository.save(Category.builder().categoryName(categoryName).build());
        Product product = productRepository.save(Product.builder()
                .productName(name)
                .unitPrice(new BigDecimal("99.99"))
                .category(category)
                .active(true)
                .stock(50)
                .build());
        ctx.setLastProductId(product.getId());
    }

    @When("the client requests the product list")
    public void requestProductList() {
        ResponseEntity<String> response = restTemplate.getForEntity("/api/v1/products", String.class);
        ctx.setLastResponse(response);
    }

    @When("the client requests that product by id")
    public void requestProductById() {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "/api/v1/products/" + ctx.getLastProductId(), String.class);
        ctx.setLastResponse(response);
    }

    @When("the admin creates a product in that category:")
    public void adminCreatesProduct(List<Map<String, String>> rows) {
        Map<String, String> data = rows.get(0);
        String body = """
                {"product_name":"%s","unit_price":%s,"category_id":%d,"stock":%s}
                """.formatted(
                        data.get("name"),
                        data.get("price"),
                        ctx.getLastCategoryId(),
                        data.getOrDefault("stock", "10")
                ).trim();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (ctx.getAccessToken() != null) {
            headers.setBearerAuth(ctx.getAccessToken());
        }
        ctx.setLastResponse(restTemplate.postForEntity(
                "/api/v1/products", new HttpEntity<>(body, headers), String.class));
    }

    @When("the client requests a product with id {long}")
    public void requestProductByExactId(long id) {
        ctx.setLastResponse(restTemplate.getForEntity("/api/v1/products/" + id, String.class));
    }

    @Then("the response contains a list of products")
    public void responseContainsProductList() throws Exception {
        JsonNode root = objectMapper.readTree(ctx.getLastResponse().getBody());
        assertThat(root.path("data").path("content").isArray()).isTrue();
    }

    @Then("the response body contains product name {string}")
    public void responseBodyContainsProductName(String name) throws Exception {
        JsonNode root = objectMapper.readTree(ctx.getLastResponse().getBody());
        assertThat(root.path("data").path("product_name").asText()).isEqualTo(name);
    }
}
