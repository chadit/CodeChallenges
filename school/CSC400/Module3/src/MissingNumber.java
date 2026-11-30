import java.util.Objects;

/** Finds the one integer missing from an array that holds every other value from 1 to n + 1. */
public final class MissingNumber {

    private MissingNumber() {}

    /**
     * Finds the integer from 1 to n + 1 that the array leaves out, where n is the array's length.
     * The array must hold n different integers, each from 1 to n + 1, in any order. Those
     * conditions aren't checked, and an array that breaks them gets a meaningless answer. An empty
     * array is missing 1. The array is read once and left unchanged.
     *
     * @param values must not be null
     * @return the one integer from 1 to n + 1 that isn't in the array
     */
    public static int find(int[] values) {
        Objects.requireNonNull(values, "values");
        // In int, (n + 1) * (n + 2) passes Integer.MAX_VALUE once the array holds 46,340 values,
        // and halving the wrapped product gives the wrong total. Both totals are long so nothing
        // depends on wraparound, and even for the largest possible array the product fits.
        long n = values.length;
        long expected = (n + 1) * (n + 2) / 2;
        long actual = 0;
        for (int value : values) {
            actual += value;
        }
        return (int) (expected - actual);
    }
}
