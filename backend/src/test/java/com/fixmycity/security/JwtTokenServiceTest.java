package com.fixmycity.security;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class JwtTokenServiceTest {

    @Autowired
    private JwtTokenService jwtTokenService;

    @Test
    void createsSignedTokenWithExpectedIdentityAndRoleClaims() {
        String token = jwtTokenService.createAccessToken(
                "citizen@example.test", List.of("CITIZEN"));

        Jwt decoded = jwtTokenService.decode(token);

        assertThat(decoded.getSubject()).isEqualTo("citizen@example.test");
        assertThat(decoded.getIssuer()).hasToString("https://fixmycity.local");
        assertThat(decoded.getClaimAsStringList("roles")).containsExactly("CITIZEN");
        assertThat(decoded.getIssuedAt()).isNotNull();
        assertThat(decoded.getExpiresAt()).isAfter(Instant.now());
    }

    @Test
    void rejectsBlankSubjects() {
        assertThatThrownBy(() -> jwtTokenService.createAccessToken(" ", List.of("CITIZEN")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
