package com.sajhastock.security;

import com.sajhastock.entity.User;
import com.sajhastock.util.ApiException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Convenience accessor for the authenticated user in the current request.
 */
@Component
public class CurrentUser {

    public User get() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AppUserDetails details)) {
            throw new ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "Not authenticated");
        }
        return details.getUser();
    }

    public Long getId() {
        return get().getId();
    }
}
