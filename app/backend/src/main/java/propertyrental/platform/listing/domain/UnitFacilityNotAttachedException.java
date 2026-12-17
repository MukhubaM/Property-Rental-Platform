package propertyrental.platform.listing.domain;

public class UnitFacilityNotAttachedException extends RuntimeException {

    public UnitFacilityNotAttachedException(Long facilityId) {
        super("Facility " + facilityId + " is not attached to this rental unit");
    }
}
