package com.perumal.lifequest.security;

import com.perumal.lifequest.model.UserAccount;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final long PRINCIPAL_TTL_MS = 15_000L;
    private static final int MAX_CACHE_ENTRIES = 500;

    private final JwtService jwtService;
    private final MongoTemplate mongoTemplate;
    private final ConcurrentHashMap<String, CachedPrincipal> principalCache = new ConcurrentHashMap<>();

    private record CachedPrincipal(String userId, String email, String role, long expiresAtMs) {}

    public JwtAuthenticationFilter(JwtService jwtService, MongoTemplate mongoTemplate) {
        this.jwtService = jwtService;
        this.mongoTemplate = mongoTemplate;
    }

    public void evictUser(String userId) {
        if (userId != null) principalCache.remove(userId);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            try {
                Claims claims = jwtService.parseToken(token);
                String userId = claims.getSubject();
                if (userId != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                    CachedPrincipal cached = loadPrincipal(userId);
                    if (cached != null) {
                        AuthUserPrincipal principal = new AuthUserPrincipal(
                                cached.userId(), cached.email(), "", cached.role());
                        UsernamePasswordAuthenticationToken authToken =
                                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
                        authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(authToken);
                    }
                }
            } catch (JwtException | IllegalArgumentException ignored) {
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }

    private CachedPrincipal loadPrincipal(String userId) {
        long now = System.currentTimeMillis();
        CachedPrincipal existing = principalCache.get(userId);
        if (existing != null && existing.expiresAtMs() > now) {
            return existing;
        }
        // Projected lookup fetches only email + role (skips passwordHash, refresh tokens, prefs)
        Query q = new Query(Criteria.where("_id").is(userId));
        q.fields().include("email").include("role");
        UserAccount user = mongoTemplate.findOne(q, UserAccount.class);
        if (user == null) {
            principalCache.remove(userId);
            return null;
        }
        CachedPrincipal fresh = new CachedPrincipal(user.getId(), user.getEmail(), user.getRole(), now + PRINCIPAL_TTL_MS);
        if (principalCache.size() >= MAX_CACHE_ENTRIES) {
            principalCache.clear();
        }
        principalCache.put(userId, fresh);
        return fresh;
    }
}
