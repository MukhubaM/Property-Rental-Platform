package propertyrental.platform.listing.domain;

public class PropertyFacilityNotAttachedException extends RuntimeException {

    public PropertyFacilityNotAttachedException(Long facilityId) {
        super("Facility " + facilityId + " is not attached to this property");
    }
}
