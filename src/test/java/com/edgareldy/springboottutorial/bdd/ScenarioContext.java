package com.edgareldy.springboottutorial.bdd;

import io.cucumber.spring.ScenarioScope;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
@ScenarioScope
public class ScenarioContext {

    private ResponseEntity<String> lastResponse;
    private String accessToken;
    private Long lastProductId;
    private Long lastCategoryId;
    private Long lastOrderId;
    private Long lastCustomerId;

    public ResponseEntity<String> getLastResponse() { return lastResponse; }
    public void setLastResponse(ResponseEntity<String> response) { this.lastResponse = response; }

    public String getAccessToken() { return accessToken; }
    public void setAccessToken(String token) { this.accessToken = token; }

    public Long getLastProductId() { return lastProductId; }
    public void setLastProductId(Long id) { this.lastProductId = id; }

    public Long getLastCategoryId() { return lastCategoryId; }
    public void setLastCategoryId(Long id) { this.lastCategoryId = id; }

    public Long getLastOrderId() { return lastOrderId; }
    public void setLastOrderId(Long id) { this.lastOrderId = id; }

    public Long getLastCustomerId() { return lastCustomerId; }
    public void setLastCustomerId(Long id) { this.lastCustomerId = id; }
}
