import java.util.ArrayList;
import java.util.List;

/**
 * A very small unit-test framework, written by us (JUnit could not be
 * downloaded in our setup). Same idea as JUnit:
 *  - every test is a small method with a name,
 *  - assertions throw an AssertionError when the result is wrong,
 *  - the runner catches the error, counts it and continues with the next test.
 */
public final class TestSuite {

    /** A test body that may throw any exception (like a JUnit test method). */
    @FunctionalInterface
    public interface TestBody {
        void run() throws Exception;
    }

    private int passed;
    private final List<String> failures = new ArrayList<>();

    public void test(String name, TestBody body) {
        try {
            body.run();
            passed++;
            System.out.println("  PASS  " + name);
        } catch (Throwable problem) {
            failures.add(name + " -> " + problem);
            System.out.println("  FAIL  " + name + " -> " + problem);
        }
    }

    public static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void assertFalse(boolean condition, String message) {
        assertTrue(!condition, message);
    }

    public static void assertEquals(Object expected, Object actual, String message) {
        boolean same = expected == null ? actual == null : expected.equals(actual);
        if (!same) {
            throw new AssertionError(message + " (expected " + expected + " but was " + actual + ")");
        }
    }

    public static void assertEquals(double expected, double actual, double tolerance, String message) {
        if (Math.abs(expected - actual) > tolerance) {
            throw new AssertionError(message + " (expected " + expected + " but was " + actual + ")");
        }
    }

    /**
     * Checks that the code throws an exception of the given type.
     * Generic method: <E extends Throwable> lets us return the exception with its real type.
     */
    public static <E extends Throwable> E assertThrows(Class<E> expectedType, TestBody body, String message) {
        try {
            body.run();
        } catch (Throwable thrown) {
            if (expectedType.isInstance(thrown)) {
                return expectedType.cast(thrown);
            }
            throw new AssertionError(message + " (wrong exception: " + thrown + ")");
        }
        throw new AssertionError(message + " (no exception was thrown)");
    }

    public int getPassed() {
        return passed;
    }

    public List<String> getFailures() {
        return failures;
    }
}
