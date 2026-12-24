package com.hung.wms.common.security;

import java.util.Optional;
import org.jspecify.annotations.NullMarked;
import org.springframework.data.domain.AuditorAware;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

// Nobody logged in -> empty, created_by stays null
@Component
public class SecurityAuditorAware implements AuditorAware<String> {
    @Override
    @NullMarked
    public Optional<String> getCurrentAuditor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken)
            return Optional.empty();
        return Optional.ofNullable(authentication.getName());
    }
}
