import java.util.List;

/**
 * Walks through size, merge, and distinct in the order the assignment lists them and prints a
 * labeled line for each, so the output reads as a record of what the bags did. It reads no input.
 */
public final class BagDemo {

    private BagDemo() {}

    /**
     * Runs the demo.
     *
     * @param args command-line arguments, which aren't used
     */
    public static void main(String[] args) {
        Bag<String> first = new Bag<>();
        Bag<String> second = new Bag<>();
        System.out.println("Created two empty bags: " + first + " and " + second);

        // The bags share apple and banana, so the merge shows counts adding up, while cherry and
        // grape are each in one bag only and show an item carried over unchanged.
        List<String> addedToFirst = List.of("apple", "banana", "apple", "cherry", "apple");
        List<String> addedToSecond = List.of("banana", "grape", "banana", "apple");
        addAll(first, addedToFirst);
        addAll(second, addedToSecond);
        System.out.println("Added to the first bag: " + String.join(", ", addedToFirst));
        System.out.println("Added to the second bag: " + String.join(", ", addedToSecond));

        System.out.println();
        printBag("First bag", first);
        printBag("Second bag", second);

        System.out.println();
        first.merge(second);
        System.out.println("Merged the second bag into the first");

        System.out.println();
        printBag("Merged bag", first);
        printBag("Second bag after the merge", second);

        System.out.println();
        Bag<String> unique = first.distinct();
        System.out.println("Made a distinct bag from the merged bag");

        System.out.println();
        printBag("Distinct bag", unique);
    }

    private static void addAll(Bag<String> bag, List<String> items) {
        for (String item : items) {
            bag.add(item);
        }
    }

    private static void printBag(String label, Bag<String> bag) {
        System.out.println(label + ": " + bag);
        System.out.printf("  size(): %d%n", bag.size());
    }
}
