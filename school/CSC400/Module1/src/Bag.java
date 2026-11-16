import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * A bag, or multiset: it holds items in no particular order and keeps duplicates. Each distinct
 * item maps to how many times it is in the bag, so adding a hundred copies stores one entry, and
 * counting or finding an item is one lookup however many copies there are. Items are matched with
 * equals and hashCode, so an item must not change in a way that changes them while it is in the
 * bag. Null items are rejected by every method with a NullPointerException.
 *
 * @param <T> the type of item the bag holds
 */
public final class Bag<T> {

    /** Only items with at least one copy are keys, so a key lookup answers contains. */
    private final Map<T, Integer> counts = new HashMap<>();

    /**
     * Adds one copy of the item, alongside any copies already in the bag.
     *
     * @param item must not be null
     */
    public void add(T item) {
        counts.merge(Objects.requireNonNull(item, "item"), 1, Integer::sum);
    }

    /**
     * Removes one copy of the item. Removing the last copy drops the item from the bag entirely.
     * An item that isn't in the bag leaves the bag unchanged.
     *
     * @param item must not be null
     */
    public void remove(T item) {
        // Returning null from the remapping function deletes the key, which keeps zero counts out.
        counts.computeIfPresent(Objects.requireNonNull(item, "item"),
                (key, copies) -> copies == 1 ? null : copies - 1);
    }

    /**
     * Tells whether at least one copy of the item is in the bag.
     *
     * @param item must not be null
     */
    public boolean contains(T item) {
        return counts.containsKey(Objects.requireNonNull(item, "item"));
    }

    /**
     * Tells how many copies of the item are in the bag.
     *
     * @param item must not be null
     * @return the number of copies, 0 when the item isn't in the bag
     */
    public int count(T item) {
        return counts.getOrDefault(Objects.requireNonNull(item, "item"), 0);
    }

    /**
     * Lists each distinct item once with its number of copies, such as "[apple x3, cherry x1]",
     * so duplicates stay visible without repeating the item. The bag promises no order, so the
     * items can appear in any order. An empty bag is "[]".
     */
    @Override
    public String toString() {
        return counts.entrySet().stream()
                .map(entry -> entry.getKey() + " x" + entry.getValue())
                .collect(Collectors.joining(", ", "[", "]"));
    }
}
