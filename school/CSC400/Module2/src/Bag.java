import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * A bag, or multiset: it holds items in no particular order and keeps duplicates. Each distinct
 * item maps to how many times it is in the bag, so adding a hundred copies stores one entry, and
 * counting or finding an item is one lookup however many copies there are. Items are matched with
 * equals and hashCode, so an item must not change in a way that changes them while it is in the
 * bag. Null items are rejected with a NullPointerException, and so is a null bag passed to merge.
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
     * Tells how many items are in the bag, counting every copy of a duplicate.
     *
     * @return the total of all copies, 0 for an empty bag
     */
    public int size() {
        // Summed from the counts each time rather than kept in a field, so no method can leave a
        // running total out of step with the copies actually stored.
        return counts.values().stream().mapToInt(Integer::intValue).sum();
    }

    /**
     * Adds every copy in the other bag to this one, so an item in both ends up with the two counts
     * added together. The other bag is left unchanged. Merging a bag into itself doubles each
     * count.
     *
     * @param otherBag must not be null
     */
    public void merge(Bag<T> otherBag) {
        // Copied first, because when otherBag is this bag the loop would otherwise walk the same
        // map it is updating.
        Map<T, Integer> incoming =
                new HashMap<>(Objects.requireNonNull(otherBag, "otherBag").counts);
        incoming.forEach((item, copies) -> counts.merge(item, copies, Integer::sum));
    }

    /**
     * Makes a new bag holding one copy of each distinct item in this bag. The two bags share no
     * storage, so adding to or removing from either one leaves the other as it was.
     *
     * @return a new bag, empty when this bag is empty
     */
    public Bag<T> distinct() {
        Bag<T> unique = new Bag<>();
        counts.keySet().forEach(unique::add);
        return unique;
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
