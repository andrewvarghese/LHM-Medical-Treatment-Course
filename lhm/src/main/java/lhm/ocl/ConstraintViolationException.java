package lhm.ocl;

/** Thrown when an OCL constraint is broken; carries the kind and the constraint id. */
public class ConstraintViolationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public enum Kind { INVARIANT, PRECONDITION, POSTCONDITION }

    private final Kind kind;
    private final String constraintId;

    public ConstraintViolationException(Kind kind, String constraintId, String message) {
        super(constraintId + " (" + kind + "): " + message);
        this.kind = kind;
        this.constraintId = constraintId;
    }

    public Kind getKind() { return kind; }
    public String getConstraintId() { return constraintId; }
}
