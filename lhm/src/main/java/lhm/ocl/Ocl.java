package lhm.ocl;

/** Evaluates OCL invariants, preconditions and postconditions written as Java conditions. */
public final class Ocl {

    private Ocl() { }

    public static void inv(String id, boolean condition, String message) {
        check(ConstraintViolationException.Kind.INVARIANT, id, condition, message);
    }

    public static void pre(String id, boolean condition, String message) {
        check(ConstraintViolationException.Kind.PRECONDITION, id, condition, message);
    }

    public static void post(String id, boolean condition, String message) {
        check(ConstraintViolationException.Kind.POSTCONDITION, id, condition, message);
    }

    /** OCL "a implies b". */
    public static boolean implies(boolean a, boolean b) {
        return !a || b;
    }

    private static void check(ConstraintViolationException.Kind kind, String id, boolean condition, String message) {
        if (!condition) {
            throw new ConstraintViolationException(kind, id, message);
        }
    }
}
