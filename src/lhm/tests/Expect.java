package lhm.tests;

import java.math.BigDecimal;
import java.util.List;

import lhm.ocl.OclViolationException;

/**
 * Small assertion helpers, so the tests run on plain Java with no JUnit jar.
 * Every method throws AssertionError with a readable message when it fails.
 */
public final class Expect {

    private Expect() {
    }

    public static void isTrue(boolean condition, String what) {
        if (!condition) {
            throw new AssertionError(what);
        }
    }

    public static void same(Object expected, Object actual, String what) {
        boolean equal = expected == null ? actual == null : expected.equals(actual);
        if (!equal) {
            throw new AssertionError(what + ": expected <" + expected + "> but got <" + actual + ">");
        }
    }

    /** Compares money by value, so 80.0 and 80.00 are treated as equal. */
    public static void money(String expected, BigDecimal actual, String what) {
        if (actual == null || new BigDecimal(expected).compareTo(actual) != 0) {
            throw new AssertionError(what + ": expected GBP " + expected + " but got GBP " + actual);
        }
    }

    /** Passes if the list of broken OCL rules contains the given rule. */
    public static void breaks(String rule, List<String> broken, String what) {
        if (!broken.contains(rule)) {
            throw new AssertionError(what + ": expected rule " + rule + " to be broken, got " + broken);
        }
    }

    /** Passes if running the code throws an OclViolationException for the given rule. */
    public static void violates(String rule, Runnable code) {
        try {
            code.run();
        } catch (OclViolationException e) {
            if (!e.getRule().endsWith(rule)) {
                throw new AssertionError("expected rule " + rule + " but " + e.getRule() + " was broken");
            }
            return;
        }
        throw new AssertionError("expected rule " + rule + " to be broken, but nothing was thrown");
    }

    /** Passes if running the code throws the given exception type. */
    public static void throwsA(Class<? extends RuntimeException> type, Runnable code) {
        try {
            code.run();
        } catch (RuntimeException e) {
            if (type.isInstance(e)) {
                return;
            }
            throw new AssertionError("expected " + type.getSimpleName() + " but got " + e);
        }
        throw new AssertionError("expected " + type.getSimpleName() + " but nothing was thrown");
    }
}
