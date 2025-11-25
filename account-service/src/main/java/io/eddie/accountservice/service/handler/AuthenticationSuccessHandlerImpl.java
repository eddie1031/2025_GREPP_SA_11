package io.eddie.accountservice.service.handler;

import io.eddie.accountservice.model.dto.AuthenticationDetails;
import io.eddie.accountservice.service.AuthenticationManager;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class AuthenticationSuccessHandlerImpl implements AuthenticationSuccessHandler {

    private final AuthenticationManager authenticationManager;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response
            , Authentication authentication)
            throws IOException, ServletException {

        AuthenticationDetails details = (AuthenticationDetails) authentication.getPrincipal();
        String token = authenticationManager.issueToken(details.getAccountCode());

        response.addHeader("token", token);

        Cookie tokenCookie = new Cookie("token", token);

        tokenCookie.setPath("/");
        tokenCookie.setHttpOnly(true);
        tokenCookie.setSecure(false);

        response.addCookie(tokenCookie);
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"status\":\"OK\",\"token\":\"" + token + "\"}");
        response.getWriter().flush();

    }

}
