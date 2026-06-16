package com.securebank.app;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
public class BankController {

    // Hardcoded in-memory data; no real DB needed for this demo
    private final Map<String, Double> accounts = new HashMap<>();

    public BankController() {
        accounts.put("alice", 1200.50);
        accounts.put("bob", 350.00);
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }

    @GetMapping("/api/balance/{user}")
    public Map<String, Object> getBalance(@PathVariable String user) {
        Map<String, Object> response = new HashMap<>();
        if (accounts.containsKey(user)) {
            response.put("user", user);
            response.put("balance", accounts.get(user));
        } else {
            response.put("error", "User not found");
        }
        return response;
    }

    @GetMapping("/api/accounts")
    public Map<String, Double> listAccounts() {
        return accounts;
    }
}
