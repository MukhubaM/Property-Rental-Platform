package propertyrental.platform.listing.domain;

public class UnitFacilityAlreadyExistsException extends RuntimeException {

    public UnitFacilityAlreadyExistsException(Long facilityId) {
        super("Facility " + facilityId + " is already attached to this rental unit");
    }
}
