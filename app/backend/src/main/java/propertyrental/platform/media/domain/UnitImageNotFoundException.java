package propertyrental.platform.media.domain;

import java.util.UUID;

public class UnitImageNotFoundException extends RuntimeException {

    public UnitImageNotFoundException(UUID imageId) {
        super("Unit image with id " + imageId + " was not found for this rental unit");
    }
}