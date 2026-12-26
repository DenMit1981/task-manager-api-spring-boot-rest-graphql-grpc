package com.example.tasks.config.security;

import io.grpc.Metadata;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.security.authentication.GrpcAuthenticationReader;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;

import java.util.Objects;

import static com.example.tasks.util.Constants.Logs.*;
import static com.example.tasks.util.Constants.Security.AUTHORIZATION_HEADER;
import static com.example.tasks.util.Constants.Security.BEARER_PREFIX;

@Configuration
@Slf4j
public class GrpcSecurityConfig {

    private static final Metadata.Key<String> AUTHORIZATION =
            Metadata.Key.of(AUTHORIZATION_HEADER, Metadata.ASCII_STRING_MARSHALLER);

    @Bean
    public GrpcAuthenticationReader grpcAuthenticationReader() {
        return (call, headers) -> {
            String authorization = headers.get(AUTHORIZATION);

            if (Objects.isNull(authorization) || authorization.isBlank()) {
                log.warn(AUTHORIZATION_METADATA_MISSING);

                return null;
            }

            String token = extractToken(authorization);

            if (token.isBlank()) {
                log.warn(JWT_TOKEN_EMPTY);

                return null;
            }

            log.info(JWT_EXTRACTED, token.length());

            return new BearerTokenAuthenticationToken(token);
        };
    }

    private String extractToken(String authorization) {
        String value = authorization.trim();

        if (hasBearerPrefix(value)) {
            return value.substring(BEARER_PREFIX.length()).trim();
        }

        return value;
    }

    private boolean hasBearerPrefix(String authorization) {
        return authorization.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length());
    }
}
