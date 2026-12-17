package propertyrental.platform.inquiry.domain;

import java.util.UUID;

// This is thrown when the user in the URL does not exist (returned as 404)
public class FavouriteUserNotFoundException extends RuntimeException {

    public FavouriteUserNotFoundException(UUID userId) {
        super("User with id " + userId + " was not found");
    }
}
