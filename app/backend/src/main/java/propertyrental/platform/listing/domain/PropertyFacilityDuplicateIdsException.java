package propertyrental.platform.listing.domain;

// This is thrown when the list of facility ids contains the same id twice (returned as 400)
public class PropertyFacilityDuplicateIdsException extends RuntimeException {

    public PropertyFacilityDuplicateIdsException() {
        super("facilityIds must not contain duplicates");
    }
}