package com.securebank.app;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BankControllerTest {

    private final BankController controller = new BankController();

    @Test
    void healthReturnsUp() {
        Map<String, String> result = controller.health();
        assertEquals("UP", result.get("status"));
    }

    @Test
    void getBalanceReturnsKnownUser() {
        Map<String, Object> result = controller.getBalance("alice");
        assertEquals("alice", result.get("user"));
        assertEquals(1200.50, result.get("balance"));
    }

    @Test
    void getBalanceReturnsErrorForUnknownUser() {
        Map<String, Object> result = controller.getBalance("eve");
        assertTrue(result.containsKey("error"));
    }
}
