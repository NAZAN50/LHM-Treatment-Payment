package lhm.tests;

import java.util.ArrayList;
import java.util.List;

/**
 * Runs every test, prints PASS or FAIL for each and a summary line.
 * Each test builds its own objects, so the tests do not depend on each other.
 * Exits with code 1 if any test fails, so it could be used by a build server.
 *
 * Run:  java -cp out lhm.tests.TestRunner
 */
public class TestRunner {

    private final List<String> names = new ArrayList<>();
    private final List<Runnable> tests = new ArrayList<>();

    public void add(String name, Runnable test) {
        names.add(name);
        tests.add(test);
    }

    public int runAll() {
        int failed = 0;
        for (int i = 0; i < tests.size(); i++) {
            try {
                tests.get(i).run();
                System.out.println("[PASS] " + names.get(i));
            } catch (AssertionError | RuntimeException e) {
                failed++;
                System.out.println("[FAIL] " + names.get(i));
                System.out.println("       " + e.getMessage());
            }
        }
        System.out.println("------------------------------------------------------------");
        System.out.println(tests.size() + " tests run: " + (tests.size() - failed) + " passed, " + failed + " failed");
        return failed;
    }

    public static void main(String[] args) {
        TestRunner runner = new TestRunner();
        PaymentTests.register(runner);
        System.exit(runner.runAll() == 0 ? 0 : 1);
    }
}
