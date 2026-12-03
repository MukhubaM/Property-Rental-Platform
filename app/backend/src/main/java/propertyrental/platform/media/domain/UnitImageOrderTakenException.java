package propertyrental.platform.media.domain;

public class UnitImageOrderTakenException extends RuntimeException {

    public UnitImageOrderTakenException(Integer displayOrder) {
        super("Display order " + displayOrder + " is already used by another image of this rental unit");
    }
}