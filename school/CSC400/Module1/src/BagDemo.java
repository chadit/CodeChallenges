import java.util.List;

/**
 * Walks through the bag's operations in the order the assignment lists them and prints a labeled
 * line for each, so the output reads as a record of what the bag did. It reads no input.
 */
public final class BagDemo {

    /** Items whose answers the demo checks: one with duplicates, one single, one never added. */
    private static final List<String> PROBES = List.of("apple", "cherry", "grape");

    private BagDemo() {}

    /**
     * Runs the demo.
     *
     * @param args command-line arguments, which aren't used
     */
    public static void main(String[] args) {
        Bag<String> bag = new Bag<>();
        System.out.println("Created an empty bag: " + bag);

        List<String> added = List.of("apple", "banana", "apple", "cherry", "apple", "banana");
        for (String item : added) {
            bag.add(item);
        }
        System.out.println("Added: " + String.join(", ", added));

        System.out.println();
        System.out.println("Bag contents: " + bag);
        printContains(bag);
        printCounts(bag);

        // One copy of a duplicated item and the only copy of another, so the second round of
        // answers shows both a count going down and an item leaving the bag.
        System.out.println();
        bag.remove("apple");
        bag.remove("cherry");
        System.out.println("Removed one apple and one cherry");

        System.out.println();
        System.out.println("Bag contents: " + bag);
        printContains(bag);
        printCounts(bag);
    }

    private static void printContains(Bag<String> bag) {
        for (String item : PROBES) {
            System.out.printf("  contains(%s): %b%n", item, bag.contains(item));
        }
    }

    private static void printCounts(Bag<String> bag) {
        for (String item : PROBES) {
            System.out.printf("  count(%s): %d%n", item, bag.count(item));
        }
    }
}
