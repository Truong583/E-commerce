package com.myapp.myapp.security;

import com.myapp.myapp.exception.ForbiddenException;
import com.myapp.myapp.exception.UnauthorizedException;
import org.springframework.stereotype.Component;

/**
 * Layer-2 Authorization (Ownership / Anti-IDOR Guard).
 * Verifies that the authenticated actor owns the target resource or holds ADMIN role.
 */
@Component
public class OwnershipGuard {

    public void requireOwnerOrAdmin(AuthenticatedUser actor, Long resourceOwnerId, String errorMessage) {
        if (actor == null) {
            throw new UnauthorizedException("Vui lòng đăng nhập để tiếp tục");
        }
        if (!actor.isAdmin() && !actor.getId().equals(resourceOwnerId)) {
            throw new ForbiddenException(errorMessage);
        }
    }
}

