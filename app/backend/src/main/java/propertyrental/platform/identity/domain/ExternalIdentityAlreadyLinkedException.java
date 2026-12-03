package propertyrental.platform.identity.domain;

// The message never says which user owns the identity
public class ExternalIdentityAlreadyLinkedException extends RuntimeException {

    public ExternalIdentityAlreadyLinkedException(String provider) {
        super("This " + provider + " identity is already linked to a user");
    }
}