package io.kbd.aigateway.security.filter;

import io.kbd.aigateway.security.model.AuthenticatedClient;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        Object principal = SecurityContextHolder.getContext().getAuthentication() != null
                ? SecurityContextHolder.getContext().getAuthentication().getPrincipal()
                : null;

        if (principal instanceof AuthenticatedClient client) {
            // TODO: implement token-bucket or sliding-window rate limiting per apiKeyId
            // Key: "ai-gateway:rate:" + client.apiKeyId(), limit: client.rateLimitRpm()
            // Use Redis or Caffeine cache for counters
        }

        chain.doFilter(request, response);
    }
}
