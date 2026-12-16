package com.graphapp.controller;

import com.graphapp.config.JwtAuthenticationFilter;
import com.graphapp.config.SecurityConfig;
import com.graphapp.dto.GraphDTO;
import com.graphapp.model.Role;
import com.graphapp.model.User;
import com.graphapp.repository.UserRepository;
import com.graphapp.service.ClusteringService;
import com.graphapp.service.GraphService;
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

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies role access on /api/user/graphs/** through the real SecurityConfig filter chain:
 * USER, CONTRIBUTOR and ADMIN all pass the graphs matcher; the admin gate still blocks USER.
 *
 * Note: there is no @EnableMethodSecurity in this app yet, so authorization on these
 * endpoints is enforced by the URL matchers in SecurityConfig (the controllers'
 * @PreAuthorize annotations are currently inert at runtime).
 *
 * JwtAuthenticationFilter loads users from the DB by JWT subject, so each valid-token
 * test mocks UserRepository to return a matching User entity.
 */
@WebMvcTest(controllers = GraphController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtService.class})
class GraphControllerRoleAccessTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private GraphService graphService;

    @MockBean
    private ClusteringService clusteringService;

    @Value("${app.jwt.secret}")
    private String secret;

    // Same key derivation as JwtService.getSigningKey()
    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
    }

    // Mirrors JwtService.generateToken claim structure: subject=email, userId, role
    private String token(String email, Role role) {
        return Jwts.builder()
                .subject(email)
                .claim("userId", 1L)
                .claim("role", role.name())
                .issuedAt(new Date(System.currentTimeMillis() - 60_000))
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(signingKey())
                .compact();
    }

    private void seedUser(String email, Role role) {
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(
                User.builder().email(email).role(role).status(com.graphapp.model.UserStatus.ACTIVE).build()));
    }

    @Test
    void contributorCanAccessGraphs() throws Exception {
        seedUser("contributor@test.com", Role.CONTRIBUTOR);
        when(graphService.getAllGraphs()).thenReturn(List.of());

        mockMvc.perform(get("/api/user/graphs")
                        .header("Authorization",
                                "Bearer " + token("contributor@test.com", Role.CONTRIBUTOR)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("[]"));
    }

    @Test
    void adminCanAccessGraphs() throws Exception {
        seedUser("admin@test.com", Role.ADMIN);
        when(graphService.getAllGraphs()).thenReturn(List.of());

        mockMvc.perform(get("/api/user/graphs")
                        .header("Authorization",
                                "Bearer " + token("admin@test.com", Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("[]"));
    }

    @Test
    void userStillWorks() throws Exception {
        seedUser("user@test.com", Role.USER);
        when(graphService.getAllGraphs()).thenReturn(List.of());

        mockMvc.perform(get("/api/user/graphs")
                        .header("Authorization",
                                "Bearer " + token("user@test.com", Role.USER)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("[]"));
    }

    @Test
    void contributorCanGenerateGraph() throws Exception {
        seedUser("contributor@test.com", Role.CONTRIBUTOR);
        when(graphService.generateGraph(any())).thenReturn(
                GraphDTO.builder().id(1L).name("generated").build());

        mockMvc.perform(post("/api/user/graphs/generate")
                        .header("Authorization",
                                "Bearer " + token("contributor@test.com", Role.CONTRIBUTOR))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"generated\",\"type\":\"UNDIRECTED\",\"vertexCount\":5,\"edgeCount\":3}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void userStillBlockedFromAdminDashboard() throws Exception {
        seedUser("user@test.com", Role.USER);

        // No handler mapped in this slice - the security filter chain rejects before dispatch,
        // which is exactly what we assert: authenticated USER but wrong role -> 403 JSON.
        mockMvc.perform(get("/api/admin/dashboard")
                        .header("Authorization",
                                "Bearer " + token("user@test.com", Role.USER)))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString("\"status\":403")));
    }
}