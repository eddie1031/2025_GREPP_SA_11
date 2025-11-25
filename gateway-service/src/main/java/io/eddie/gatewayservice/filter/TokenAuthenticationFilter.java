package io.eddie.gatewayservice.filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.eddie.core.model.web.TokenAuthorizationResponse;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpCookie;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.Optional;

@Component
public class TokenAuthenticationFilter extends AbstractGatewayFilterFactory<TokenAuthenticationFilter.Config> {

    @Value("${custom.jwt.secrets.app-key}")
    private String secretKey;

    private final ObjectMapper om = new ObjectMapper();
    private final Logger log = LoggerFactory.getLogger(this.getClass());

    public static class Config {
    }

    public TokenAuthenticationFilter() {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {

            ServerHttpResponse response = exchange.getResponse();
            ServerHttpRequest request = exchange.getRequest();

            if (!request.getHeaders().containsKey(HttpHeaders.AUTHORIZATION) && !request.getCookies().containsKey("token")) {

                log.error("Token is empty or cookie is empty");

                return response.writeWith(
                        Flux.just(
                                writeUnAuthorizationResponseBody(response)
                        )
                );
            }

            Optional<String> tokenOptional = resolveToken(request);

            String token = tokenOptional.orElseThrow(() -> new IllegalArgumentException("Token is empty"));

            if (!isValidToken(token)) {
                return response.writeWith(
                        Flux.just(
                                writeUnAuthorizationResponseBody(response)
                        )
                );
            }

            Jws<Claims> claims = getClaims(token);

            String accountCode = claims.getPayload().get("accountCode").toString();

            ServerHttpRequest mutatedRequest = request.mutate()
                    .header("X-CODE", accountCode)
                    .build();


            return chain.filter(exchange.mutate().request(mutatedRequest).build());
        };
    }

    private DataBuffer writeUnAuthorizationResponseBody(ServerHttpResponse response) {
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().add(HttpHeaders.CONTENT_TYPE, "application/json");
        TokenAuthorizationResponse body = new TokenAuthorizationResponse("Unauthorized");
        return response.bufferFactory().wrap(writeResponseBody(body));
    }

    private byte[] writeResponseBody(TokenAuthorizationResponse body) {
        try {
            return om.writeValueAsBytes(body);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize response body", e);
            throw new RuntimeException(e);
        }
    }

    /*
     * Token related
     */

    private Optional<String> resolveToken(ServerHttpRequest request) {

        /**
         * request.getHeaders().get("Authorization")는 List<String>을 반환합니다.
         * 이 리스트에 값이 없을 경우 toString() 메서드를 호출하면 NullPointerException이 발생합니다.
         * getFirst()는 첫 번째 요소를 안전하게 가져오며, 값이 없으면 null을 반환합니다.
         * HttpHeaders.AUTHORIZATION 상수를 사용하면 오타를 방지하고 가독성을 높일 수 있습니다.
         */
        String bearerToken = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);


        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return Optional.of(bearerToken.substring(7));
        }

        /**
         * ServerHttpRequest.getCookies()는 MultiValueMap<String, HttpCookie> 타입의 객체를 반환합니다.
         * 이 객체는 하나의 쿠키 이름에 여러 값을 가질 수 있는 맵(Map) 구조입니다.
         * getFirst("token") 메서드를 사용하면 "token"이라는 이름을 가진 첫 번째 쿠키를 맵에서 직접 안전하고 효율적으로 가져올 수 있습니다.
         */
        HttpCookie tokenCookie = request.getCookies().getFirst("token");
        if (tokenCookie != null) {
            return Optional.of(tokenCookie.getValue());
        }

        return Optional.empty();
    }

    private boolean isValidToken(String token) {

        try {
            getClaims(token);
            return true;
        } catch (JwtException e) {
            log.info("Invalid JWT Token was detected: {}  msg : {}", token, e.getMessage());
            System.out.println("Invalid Token signature");
        } catch (IllegalStateException e) {
            log.info("JWT claims String is empty: {}  msg : {}", token, e.getMessage());
        } catch (Exception e) {
            log.error("an error raised from validating token : {}  msg : {}", token, e.getMessage());
        }

        return false;

    }

    private Jws<Claims> getClaims(String token) {
        return Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(secretKey.getBytes()))
                .build()
                .parseSignedClaims(token);
    }

}
