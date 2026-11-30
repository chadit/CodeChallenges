import java.util.Arrays;

/**
 * Prints the missing integer for a few fixed arrays, starting with the example from the
 * assignment. The arrays are written out by hand instead of drawn at random, so every run prints
 * the same lines. It reads no input.
 */
public final class MissingNumberDemo {

    private MissingNumberDemo() {}

    /**
     * Runs the demo.
     *
     * @param args command-line arguments, which aren't used
     */
    public static void main(String[] args) {
        show("Assignment example", new int[] {3, 6, 5, 1, 4});
        show("First value missing", new int[] {4, 2, 5, 3});
        show("Last value missing", new int[] {2, 4, 1, 3});
        show("Single value", new int[] {2});
        show("Empty array", new int[] {});
    }

    private static void show(String label, int[] values) {
        System.out.printf("%s, range 1 to %d: %s is missing %d%n",
                label, values.length + 1, Arrays.toString(values), MissingNumber.find(values));
    }
}
