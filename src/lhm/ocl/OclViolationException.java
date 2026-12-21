package lhm.ocl;

/**
 * Thrown when an OCL pre-condition, post-condition or invariant is broken.
 * The rule name is kept on its own so a test can check which rule failed.
 */
public class OclViolationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String rule;

    public OclViolationException(String rule, String message) {
        super("OCL rule " + rule + " broken: " + message);
        this.rule = rule;
    }

    public String getRule() {
        return rule;
    }
}
