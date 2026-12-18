package propertyrental.platform.identity.domain;

import java.util.UUID;

public class UserRoleNotAssignedException extends RuntimeException {

    public UserRoleNotAssignedException(UUID userId, Long roleId) {
        super("User " + userId + " does not have role " + roleId);
    }
}