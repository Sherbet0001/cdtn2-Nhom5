package com.marketplace;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketplace.config.JwtProperties;
import com.marketplace.security.JwtProvider;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.io.support.ResourcePropertySource;

import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtExpirationConfigurationTest {
    @Test
    void jwtExpiration_FR02_secondsOverride_matchesSignedClaims() {
        new ApplicationContextRunner()
                .withInitializer(context -> {
                    try {
                        context.getEnvironment().getPropertySources().addLast(
                                new ResourcePropertySource("file:src/main/resources/application.properties"));
                    } catch (java.io.IOException ex) {
                        throw new IllegalStateException("Không tải được cấu hình JWT", ex);
                    }
                })
                .withUserConfiguration(JwtProperties.class, JwtProvider.class)
                .withPropertyValues("JWT_EXPIRATION_SECONDS=180", "JWT_SECRET=" + UUID.randomUUID())
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    JwtProvider provider = context.getBean(JwtProvider.class);
                    assertThat(provider.getExpirationSeconds()).isEqualTo(180);
                    String jwt = provider.generateToken(1L, "student@fixture.invalid", "STUDENT");
                    var claims = new ObjectMapper().readTree(Base64.getUrlDecoder().decode(jwt.split("\\.")[1]));
                    assertThat(claims.path("exp").longValue() - claims.path("iat").longValue()).isEqualTo(180);
                    assertThat(provider.validateAndExtractPrincipal(jwt).getId()).isEqualTo(1L);
                });
    }
}
