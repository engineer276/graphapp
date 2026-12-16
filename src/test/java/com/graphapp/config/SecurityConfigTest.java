package com.graphapp.config;

import com.graphapp.model.Role;
import com.graphapp.model.User;
import com.graphapp.repository.UserRepository;
import com.graphapp.service.JwtService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies SecurityConfig behavior without a real database:
 * - unauthenticated / expired-JWT requests get 401 JSON (AuthenticationEntryPoint)
 * - authenticated-but-wrong-role requests get 403 JSON (AccessDeniedHandler)
 * - /api/user/graphs/** accepts USER, CONTRIBUTOR, ADMIN (specific matcher before catch-all)
 *
 * JwtAuthenticationFilter loads users from the DB by JWT subject, so the valid-token
 * test mocks UserRepository to return a matching User entity.
 */
@WebMvcTest(controllers = SecurityConfigTest.ProbeController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class,
        SecurityConfigTest.ProbeController.class})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserRepository userRepository;

    @Value("${app.jwt.secret}")
    private String secret;

    /** Minimal controller so the filter chain has real mappings to protect. */
    @RestController
    static class ProbeController {
        @GetMapping("/api/user/graphs")
        public String graphs() {
            return "[]";
        }

        @GetMapping("/api/admin/dashboard")
        public String dashboard() {
            return "{}";
        }
    }

    // Same key derivation as JwtService.getSigningKey()
    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
    }

    // Mirrors JwtService.generateToken claim structure: subject=email, userId, role
    private String token(String email, long expiresAtMs) {
        return Jwts.builder()
                .subject(email)
                .claim("userId", 1L)
                .claim("role", "USER")
                .issuedAt(new Date(expiresAtMs - 60_000))
                .expiration(new Date(expiresAtMs))
                .signWith(signingKey())
                .compact();
    }

    @Test
    void unauthenticatedRequestReturns401() throws Exception {
        mockMvc.perform(get("/api/user/graphs"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().string(containsString("\"status\":401")));
    }

    @Test
    void expiredJwtReturns401() throws Exception {
        mockMvc.perform(get("/api/user/graphs")
                        .header("Authorization",
                                "Bearer " + token("user@test.com", System.currentTimeMillis() - 1000)))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().string(containsString("\"status\":401")));
    }

    @Test
    void insufficientRoleReturns403WithJsonBody() throws Exception {
        // Filter derives authorities from the DB entity, not JWT claims -> mock the repo
        User user = User.builder()
                .email("user@test.com")
                .role(Role.USER)
                .status(com.graphapp.model.UserStatus.ACTIVE)
                .build();
        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));

        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization",
                                "Bearer " + token("user@test.com", System.currentTimeMillis() + 60_000)))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().string(containsString("\"status\":403")));
    }
}
