package propertyrental.platform.listing.domain;

// This exception is thrown when a create request names an owner, type, province, city or suburb that does not exist (returned as 400)
public class PropertyReferenceNotFoundException extends RuntimeException {

    public PropertyReferenceNotFoundException(String field, Object id) {
        super("The " + field + " '" + id + "' does not exist");
    }
}