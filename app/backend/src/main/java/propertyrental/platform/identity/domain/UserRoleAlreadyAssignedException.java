package propertyrental.platform.identity.domain;

import java.util.UUID;

public class UserRoleAlreadyAssignedException extends RuntimeException {

    public UserRoleAlreadyAssignedException(UUID userId, Long roleId) {
        super("User " + userId + " already has role " + roleId);
    }
}
