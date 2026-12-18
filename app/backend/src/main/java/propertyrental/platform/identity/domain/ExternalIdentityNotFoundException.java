package propertyrental.platform.identity.domain;

import java.util.UUID;

// This is used for both "no such identity" and "this identity belongs to another user" so that the response never reveals ownership
public class ExternalIdentityNotFoundException extends RuntimeException {

    public ExternalIdentityNotFoundException(UUID identityId) {
        super("External identity with id " + identityId + " was not found for this user");
    }
}
