package io.kbd.aigateway.security.model;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public record AuthenticatedClient(
        String apiKeyId,
        String tenantId,
        String tenantName,
        boolean admin,
        int rateLimitRpm
) implements UserDetails {

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return admin ? List.of(() -> "ROLE_ADMIN", () -> "ROLE_USER") : List.of(() -> "ROLE_USER");
    }

    @Override public String getPassword() { return null; }
    @Override public String getUsername() { return tenantId + ":" + apiKeyId; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return true; }
}
