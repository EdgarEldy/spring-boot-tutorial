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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

public class CartSteps {

    @Autowired private TestRestTemplate restTemplate;
    @Autowired private ScenarioContext ctx;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private ObjectMapper objectMapper;

    @Given("a seeded product {string} in category {string} with stock {int}")
    public void seedProductWithStock(String name, String categoryName, int stock) {
        Category category = categoryRepository.save(Category.builder().categoryName(categoryName).build());
        Product product = productRepository.save(Product.builder()
                .productName(name)
                .unitPrice(new BigDecimal("49.99"))
                .category(category)
                .active(true)
                .stock(stock)
                .build());
        ctx.setLastProductId(product.getId());
    }

    @When("the user adds {int} units to the cart")
    public void addToCart(int quantity) {
        String body = """
                {"product_id":%d,"quantity":%d}
                """.formatted(ctx.getLastProductId(), quantity).trim();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(ctx.getAccessToken());
        restTemplate.postForEntity("/api/v1/cart/items", new HttpEntity<>(body, headers), String.class);
    }

    @When("the user places an order")
    public void placeOrder() throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(ctx.getAccessToken());
        ResponseEntity<String> response = restTemplate.postForEntity(
                "/api/v1/orders", new HttpEntity<>(null, headers), String.class);
        ctx.setLastResponse(response);
        if (response.getStatusCode().is2xxSuccessful()) {
            JsonNode root = objectMapper.readTree(response.getBody());
            ctx.setLastOrderId(root.path("data").path("id").asLong());
        }
    }

    @When("the user views the cart")
    public void viewCart() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(ctx.getAccessToken());
        ctx.setLastResponse(restTemplate.exchange(
                "/api/v1/cart", HttpMethod.GET, new HttpEntity<>(headers), String.class));
    }

    @Then("the order contains product {string}")
    public void orderContainsProduct(String productName) throws Exception {
        JsonNode items = objectMapper.readTree(ctx.getLastResponse().getBody())
                .path("data").path("items");
        assertThat(items.isArray()).isTrue();
        boolean found = false;
        for (JsonNode item : items) {
            if (productName.equals(item.path("product_name").asText())) {
                found = true;
                break;
            }
        }
        assertThat(found).as("Order should contain product '%s'", productName).isTrue();
    }

    @Then("the cart is empty after checkout")
    public void cartIsEmptyAfterCheckout() throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(ctx.getAccessToken());
        ResponseEntity<String> cartResponse = restTemplate.exchange(
                "/api/v1/cart", HttpMethod.GET, new HttpEntity<>(headers), String.class);
        JsonNode items = objectMapper.readTree(cartResponse.getBody()).path("data").path("items");
        assertThat(items.isEmpty()).isTrue();
    }
}
