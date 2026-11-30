import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Checks the missing number search and the demo around it without a test framework, since the
 * coursework build is plain javac. Run with "make test"; a non-zero exit code means at least one
 * check failed.
 */
public final class MissingNumberChecks {

    private static final String NL = System.lineSeparator();

    /** Number of failed checks, used for the exit code. */
    private static int failures = 0;

    /** Number of check methods that ended early by throwing, also used for the exit code. */
    private static int aborted = 0;

    /** A check paired with the name the report uses when it throws. */
    private record NamedCheck(String name, Runnable body) {}

    private MissingNumberChecks() {}

    /**
     * Runs every check and exits non-zero when any fail or throw.
     *
     * @param args command-line arguments, which aren't used
     */
    public static void main(String[] args) {
        List<NamedCheck> checks = List.of(
                new NamedCheck(
                        "the assignment example is missing 2",
                        MissingNumberChecks::theAssignmentExampleIsMissingTwo),
                new NamedCheck(
                        "every possible missing value is found for one array size",
                        MissingNumberChecks::everyPossibleMissingValueIsFoundForOneArraySize),
                new NamedCheck(
                        "a missing 1 and a missing n + 1 are found",
                        MissingNumberChecks::aMissingOneAndAMissingLastValueAreFound),
                new NamedCheck(
                        "single-element arrays",
                        MissingNumberChecks::singleElementArrays),
                new NamedCheck(
                        "an empty array is missing 1",
                        MissingNumberChecks::anEmptyArrayIsMissingOne),
                new NamedCheck(
                        "a null array is rejected",
                        MissingNumberChecks::aNullArrayIsRejected),
                new NamedCheck(
                        "a large array where an int expected total is wrong",
                        MissingNumberChecks::aLargeArrayWhereAnIntExpectedTotalIsWrong),
                new NamedCheck(
                        "the input array is left unchanged",
                        MissingNumberChecks::theInputArrayIsLeftUnchanged),
                new NamedCheck(
                        "demo prints the missing value for each array",
                        MissingNumberChecks::demoPrintsTheMissingValueForEachArray));

        for (NamedCheck check : checks) {
            runContained(check);
        }

        if (failures > 0 || aborted > 0) {
            System.out.printf(
                    "%d check(s) failed and %d of %d check method(s) aborted.%n",
                    failures, aborted, checks.size());
            System.exit(1);
        }

        System.out.printf("All checks passed. (%d check methods)%n", checks.size());
    }

    /**
     * Runs one check and keeps a throw from ending the run. Without this a single unexpected
     * exception cancels every later check and the tally never prints.
     *
     * @param check check to run
     */
    private static void runContained(NamedCheck check) {
        try {
            check.body().run();
        } catch (RuntimeException thrown) {
            // Errors are deliberately not caught: a JVM that is already unwell should stop, not
            // keep reporting checks.
            aborted++;
            System.out.println("ABORTED: " + check.name() + " threw " + thrown);
        }
    }

    private static void theAssignmentExampleIsMissingTwo() {
        checkEquals(2, MissingNumber.find(new int[] {3, 6, 5, 1, 4}),
                "3 6 5 1 4 from the range 1 to 6 is missing 2");
    }

    private static void everyPossibleMissingValueIsFoundForOneArraySize() {
        int length = 7;
        for (int missing = 1; missing <= length + 1; missing++) {
            int[] values = arrayWithout(length, missing);
            checkEquals(missing, MissingNumber.find(values),
                    Arrays.toString(values) + " is missing " + missing);
        }
    }

    private static void aMissingOneAndAMissingLastValueAreFound() {
        for (int length : new int[] {2, 10, 1000}) {
            checkEquals(1, MissingNumber.find(arrayWithout(length, 1)),
                    "length " + length + " without 1 is missing 1");
            checkEquals(length + 1, MissingNumber.find(arrayWithout(length, length + 1)),
                    "length " + length + " without " + (length + 1) + " is missing "
                            + (length + 1));
        }
    }

    private static void singleElementArrays() {
        checkEquals(2, MissingNumber.find(new int[] {1}), "[1] from the range 1 to 2 is missing 2");
        checkEquals(1, MissingNumber.find(new int[] {2}), "[2] from the range 1 to 2 is missing 1");
    }

    private static void anEmptyArrayIsMissingOne() {
        checkEquals(1, MissingNumber.find(new int[0]), "the range 1 to 1 leaves only 1 to miss");
    }

    private static void aNullArrayIsRejected() {
        try {
            MissingNumber.find(null);
            check(false, "find(null)", "nothing was thrown");
        } catch (RuntimeException thrown) {
            check(thrown instanceof NullPointerException && "values".equals(thrown.getMessage()),
                    "find(null)",
                    "expected NullPointerException \"values\", got " + thrown);
        }
    }

    private static void aLargeArrayWhereAnIntExpectedTotalIsWrong() {
        int length = 200_000;
        // An int running total still lands on the right answer after the final cast, because
        // the wraparound cancels out. Halving a wrapped (n + 1) * (n + 2) does not, so this guard
        // confirms the int formula really is wrong at this length, and the checks below catch it.
        int intExpected = (length + 1) * (length + 2) / 2;
        long longExpected = (long) (length + 1) * (length + 2) / 2;
        check(intExpected != (int) longExpected,
                "an int (n + 1) * (n + 2) / 2 gives the wrong total at length " + length,
                "the int formula still matches, so this check would not catch it");

        for (int missing : new int[] {1, 100_000, length + 1}) {
            checkEquals(missing, MissingNumber.find(arrayWithout(length, missing)),
                    "length " + length + " without " + missing + " is missing " + missing);
        }
    }

    private static void theInputArrayIsLeftUnchanged() {
        int[] values = {3, 6, 5, 1, 4};
        int[] before = values.clone();
        MissingNumber.find(values);
        check(Arrays.equals(before, values), "find leaves the array as it was",
                "got " + Arrays.toString(values));
    }

    private static void demoPrintsTheMissingValueForEachArray() {
        List<String> lines = Arrays.asList(
                captureOutput(() -> MissingNumberDemo.main(new String[0])).split(NL));
        List<String> expected = List.of(
                "Assignment example, range 1 to 6: [3, 6, 5, 1, 4] is missing 2",
                "First value missing, range 1 to 5: [4, 2, 5, 3] is missing 1",
                "Last value missing, range 1 to 5: [2, 4, 1, 3] is missing 5",
                "Single value, range 1 to 2: [2] is missing 1",
                "Empty array, range 1 to 1: [] is missing 1");
        checkEquals(expected, lines, "the demo prints one labeled line per array, in order");
    }

    /**
     * Builds an array of the given length holding every value from 1 to length + 1 except the
     * missing one. The values run from high to low, so the search can't rely on sorted input.
     */
    private static int[] arrayWithout(int length, int missing) {
        return IntStream.iterate(length + 1, value -> value >= 1, value -> value - 1)
                .filter(value -> value != missing)
                .toArray();
    }

    /** Runs an action with System.out redirected and returns what it printed. */
    private static String captureOutput(Runnable action) {
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try (PrintStream redirect = new PrintStream(captured, true, StandardCharsets.UTF_8)) {
            System.setOut(redirect);
            action.run();
        } finally {
            System.setOut(original);
        }

        return captured.toString(StandardCharsets.UTF_8);
    }

    private static void checkEquals(Object expected, Object actual, String description) {
        check(expected.equals(actual), description,
                "expected \"" + expected + "\", got \"" + actual + "\"");
    }

    /** Prints PASS or FAIL and counts failures for the exit code; the detail shows only on FAIL. */
    private static void check(boolean condition, String description, String detail) {
        if (condition) {
            System.out.println("PASS: " + description);
            return;
        }

        failures++;
        System.out.println("FAIL: " + description + (detail.isEmpty() ? "" : " (" + detail + ")"));
    }
}
