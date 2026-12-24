package com.financemanager.server.dto;

public record FinanceAuthResponse(Long userId, String username, String token) {
}
