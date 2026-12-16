package com.graphapp.config;

import com.graphapp.model.Role;
import com.graphapp.model.User;
import com.graphapp.model.UserStatus;
import com.graphapp.repository.UserRepository;
import com.graphapp.service.JwtService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {
    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @ParameterizedTest
    @EnumSource(UserStatus.class)
    void authenticatesOnlyActiveAccountsEvenWithAValidToken(UserStatus status) throws Exception {
        JwtService jwtService = mock(JwtService.class);
        UserRepository users = mock(UserRepository.class);
        Claims claims = mock(Claims.class);
        when(jwtService.validateToken("valid-token")).thenReturn(true);
        when(jwtService.extractClaims("valid-token")).thenReturn(claims);
        when(claims.getSubject()).thenReturn("user@example.com");
        when(users.findByEmail("user@example.com")).thenReturn(Optional.of(User.builder()
                .email("user@example.com").role(Role.USER).status(status).build()));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        new JwtAuthenticationFilter(jwtService, users).doFilter(request, response, chain);

        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (status == UserStatus.ACTIVE) {
            assertNotNull(authentication);
            assertEquals("user@example.com", authentication.getName());
        } else {
            assertNull(authentication, "A " + status + " account must not retain JWT access");
        }
        verify(chain).doFilter(request, response);
    }
}
