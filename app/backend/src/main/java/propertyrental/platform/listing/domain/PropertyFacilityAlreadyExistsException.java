package propertyrental.platform.listing.domain;

public class PropertyFacilityAlreadyExistsException extends RuntimeException {

    public PropertyFacilityAlreadyExistsException(Long facilityId) {
        super("Facility " + facilityId + " is already attached to this property");
    }
}