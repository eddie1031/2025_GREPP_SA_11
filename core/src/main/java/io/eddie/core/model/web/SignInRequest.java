package io.eddie.core.model.web;

public record SignInRequest(
        String username,
        String password
) {
}
