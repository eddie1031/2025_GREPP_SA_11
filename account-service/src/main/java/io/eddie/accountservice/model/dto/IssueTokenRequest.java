package io.eddie.accountservice.model.dto;

import java.util.Map;

public record IssueTokenRequest(
        Map<String, Object> claims
) {
}
