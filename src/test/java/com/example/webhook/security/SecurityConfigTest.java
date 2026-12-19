
package com.example.webhook.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.webhook.config.JwtConfig;
import com.example.webhook.config.PasswordEncoderConfig;
import com.example.webhook.config.SecurityConfig;
import com.example.webhook.controller.OutboxAdminController;
import com.example.webhook.repository.UserRepository;
import com.example.webhook.service.OutboxEventService;

@WebMvcTest(controllers = OutboxAdminController.class)
@AutoConfigureMockMvc
@Import({
    SecurityConfig.class,
    JwtConfig.class,
    PasswordEncoderConfig.class,
    CustomUserDetailsService.class,
    JwtRoleConverter.class
})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private OutboxEventService outboxEventService;

    @Test
    void shouldRejectAdminRequestWithoutToken() throws Exception {

        mockMvc.perform(
            post("/admin/outbox/00000000-0000-0000-0000-000000000000/retry")
        )
        .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectUserRoleFromAdminEndpoint() throws Exception {

        String token = createToken("peter", List.of("ROLE_USER"));

        mockMvc.perform(
            post("/admin/outbox/00000000-0000-0000-0000-000000000000/retry")
                .header("Authorization", "Bearer " + token)
        )
        .andExpect(status().isForbidden());
    }

    private String createToken(String username, List<String> roles) {

        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plusSeconds(900);

        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer("webhook-api")
            .issuedAt(issuedAt)
            .expiresAt(expiresAt)
            .subject(username)
            .claim("roles", roles)
            .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        return jwtEncoder.encode(
            JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }

    @Test
void shouldAllowAdminRoleToAccessAdminEndpoint() throws Exception {

    String token = createToken("admin", List.of("ROLE_ADMIN"));

    Mockito.when(outboxEventService.retryExhaustedEvent(
        UUID.fromString("00000000-0000-0000-0000-000000000000")
    )).thenReturn(true);

    mockMvc.perform(
        post("/admin/outbox/00000000-0000-0000-0000-000000000000/retry")
            .header("Authorization", "Bearer " + token)
    )
    .andExpect(status().isOk());
}

@Test
void shouldRejectInvalidToken() throws Exception {

    mockMvc.perform(
        post("/admin/outbox/00000000-0000-0000-0000-000000000000/retry")
            .header("Authorization", "Bearer invalid-token")
    )
    .andExpect(status().isUnauthorized());
}

@Test
void shouldRejectExpiredToken() throws Exception {

    Instant issuedAt = Instant.now().minusSeconds(1200);
    Instant expiresAt = Instant.now().minusSeconds(600);

    JwtClaimsSet claims = JwtClaimsSet.builder()
        .issuer("webhook-api")
        .issuedAt(issuedAt)
        .expiresAt(expiresAt)
        .subject("admin")
        .claim("roles", List.of("ROLE_ADMIN"))
        .build();

    JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

    String expiredToken = jwtEncoder.encode(
        JwtEncoderParameters.from(header, claims)
    ).getTokenValue();

    mockMvc.perform(
        post("/admin/outbox/00000000-0000-0000-0000-000000000000/retry")
            .header("Authorization", "Bearer " + expiredToken)
    )
    .andExpect(status().isUnauthorized());
}
}
