package com.graphapp.config;

import com.graphapp.model.UserStatus;
import com.graphapp.repository.UserRepository;
import com.graphapp.service.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            if (jwtService.validateToken(token)) {
                try {
                    String email = jwtService.extractClaims(token).getSubject();
                    userRepository.findByEmail(email)
                            .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                            .ifPresent(user -> {
                                var authorities = JwtService.authoritiesFor(user);
                                var auth = new UsernamePasswordAuthenticationToken(
                                        user.getEmail(), null, authorities);
                                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                                SecurityContextHolder.getContext().setAuthentication(auth);
                            });
                } catch (Exception ignored) {
                    // invalid token claims -> no authentication set
                }
            }
        }
        filterChain.doFilter(request, response);
    }
}
