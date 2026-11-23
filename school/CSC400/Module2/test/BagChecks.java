import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Checks the bag and the demo around it without a test framework, since the coursework build is
 * plain javac. Run with "make test"; a non-zero exit code means at least one check failed.
 */
public final class BagChecks {

    private static final String NL = System.lineSeparator();

    /** Number of failed checks, used for the exit code. */
    private static int failures = 0;

    /** Number of check methods that ended early by throwing, also used for the exit code. */
    private static int aborted = 0;

    /** A check paired with the name the report uses when it throws. */
    private record NamedCheck(String name, Runnable body) {}

    private BagChecks() {}

    /**
     * Runs every check and exits non-zero when any fail or throw.
     *
     * @param args command-line arguments, which aren't used
     */
    public static void main(String[] args) {
        List<NamedCheck> checks = List.of(
                new NamedCheck(
                        "an empty bag contains nothing and counts zero",
                        BagChecks::anEmptyBagContainsNothingAndCountsZero),
                new NamedCheck(
                        "add makes an item found with a count of one",
                        BagChecks::addMakesAnItemFoundWithACountOfOne),
                new NamedCheck(
                        "duplicates are counted separately per item",
                        BagChecks::duplicatesAreCountedSeparatelyPerItem),
                new NamedCheck(
                        "remove takes away one copy of a duplicate",
                        BagChecks::removeTakesAwayOneCopyOfADuplicate),
                new NamedCheck(
                        "remove of the last copy drops the item",
                        BagChecks::removeOfTheLastCopyDropsTheItem),
                new NamedCheck(
                        "remove of an absent item changes nothing",
                        BagChecks::removeOfAnAbsentItemChangesNothing),
                new NamedCheck(
                        "a bag of integers matches by value",
                        BagChecks::aBagOfIntegersMatchesByValue),
                new NamedCheck(
                        "every method rejects a null item",
                        BagChecks::everyMethodRejectsANullItem),
                new NamedCheck(
                        "toString lists each item once with its copies",
                        BagChecks::toStringListsEachItemOnceWithItsCopies),
                new NamedCheck(
                        "size of an empty bag is zero",
                        BagChecks::sizeOfAnEmptyBagIsZero),
                new NamedCheck(
                        "size counts every copy and follows add and remove",
                        BagChecks::sizeCountsEveryCopyAndFollowsAddAndRemove),
                new NamedCheck(
                        "merge adds counts and leaves the other bag unchanged",
                        BagChecks::mergeAddsCountsAndLeavesTheOtherBagUnchanged),
                new NamedCheck(
                        "merge with an empty bag on either side",
                        BagChecks::mergeWithAnEmptyBagOnEitherSide),
                new NamedCheck(
                        "merge of a bag into itself doubles each count",
                        BagChecks::mergeOfABagIntoItselfDoublesEachCount),
                new NamedCheck(
                        "merge rejects a null bag",
                        BagChecks::mergeRejectsANullBag),
                new NamedCheck(
                        "distinct keeps one copy of each item and leaves the original",
                        BagChecks::distinctKeepsOneCopyOfEachItemAndLeavesTheOriginal),
                new NamedCheck(
                        "distinct of an empty bag is empty",
                        BagChecks::distinctOfAnEmptyBagIsEmpty),
                new NamedCheck(
                        "distinct result is independent of the original",
                        BagChecks::distinctResultIsIndependentOfTheOriginal),
                new NamedCheck(
                        "demo shows sizes, the merged counts, and the distinct items",
                        BagChecks::demoShowsSizesTheMergedCountsAndTheDistinctItems));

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

    private static void anEmptyBagContainsNothingAndCountsZero() {
        Bag<String> bag = new Bag<>();
        check(!bag.contains("apple"), "an empty bag doesn't contain apple");
        checkEquals(0, bag.count("apple"), "an empty bag counts zero apples");
    }

    private static void addMakesAnItemFoundWithACountOfOne() {
        Bag<String> bag = new Bag<>();
        bag.add("apple");
        check(bag.contains("apple"), "the added item is found");
        checkEquals(1, bag.count("apple"), "one add gives one copy");
        check(!bag.contains("banana"), "an item never added is still not found");
    }

    private static void duplicatesAreCountedSeparatelyPerItem() {
        Bag<String> bag = bagOf("apple", "banana", "apple", "apple", "banana");
        checkEquals(3, bag.count("apple"), "three apples added, three counted");
        checkEquals(2, bag.count("banana"), "two bananas added, two counted");
    }

    private static void removeTakesAwayOneCopyOfADuplicate() {
        Bag<String> bag = bagOf("apple", "apple", "apple", "banana");
        bag.remove("apple");
        checkEquals(2, bag.count("apple"), "one remove takes away exactly one apple");
        check(bag.contains("apple"), "the remaining copies keep apple in the bag");
        checkEquals(1, bag.count("banana"), "other items are untouched");
    }

    private static void removeOfTheLastCopyDropsTheItem() {
        Bag<String> bag = bagOf("apple", "apple");
        bag.remove("apple");
        bag.remove("apple");
        check(!bag.contains("apple"), "no copies left means apple is gone");
        checkEquals(0, bag.count("apple"), "no copies left counts zero");
        checkEquals("[]", bag.toString(), "the emptied bag prints as empty");

        bag.add("apple");
        checkEquals(1, bag.count("apple"), "adding after emptying starts again from one");
    }

    private static void removeOfAnAbsentItemChangesNothing() {
        Bag<String> bag = bagOf("apple");
        bag.remove("banana");
        checkEquals("[apple x1]", bag.toString(),
                "removing an absent item leaves the bag as it was");

        Bag<String> empty = new Bag<>();
        empty.remove("apple");
        checkEquals(0, empty.count("apple"), "removing from an empty bag doesn't go below zero");
    }

    private static void aBagOfIntegersMatchesByValue() {
        Bag<Integer> bag = new Bag<>();
        bag.add(1000);
        bag.add(Integer.valueOf(1000));
        bag.add(7);
        checkEquals(2, bag.count(1000), "equal integers from separate boxes count as one item");
        bag.remove(7);
        check(!bag.contains(7), "removing the only 7 drops it");
        checkEquals("[1000 x2]", bag.toString(), "integers print with their copies");
    }

    private static void everyMethodRejectsANullItem() {
        Bag<String> bag = bagOf("apple");
        checkThrowsNull(() -> bag.add(null), "item", "add(null)");
        checkThrowsNull(() -> bag.remove(null), "item", "remove(null)");
        checkThrowsNull(() -> bag.contains(null), "item", "contains(null)");
        checkThrowsNull(() -> bag.count(null), "item", "count(null)");
        checkEquals("[apple x1]", bag.toString(), "rejected calls leave the bag unchanged");
    }

    private static void toStringListsEachItemOnceWithItsCopies() {
        checkEquals("[]", new Bag<String>().toString(), "an empty bag");

        String printed = bagOf("apple", "banana", "apple", "cherry", "apple").toString();
        check(printed.startsWith("[") && printed.endsWith("]"), "the list is bracketed",
                "got \"" + printed + "\"");
        checkEquals(Set.of("apple x3", "banana x1", "cherry x1"), entries(printed),
                "each item appears once with its count, in any order");
    }

    private static void sizeOfAnEmptyBagIsZero() {
        checkEquals(0, new Bag<String>().size(), "a new bag has size zero");
    }

    private static void sizeCountsEveryCopyAndFollowsAddAndRemove() {
        Bag<String> bag = bagOf("apple", "banana", "apple", "apple");
        checkEquals(4, bag.size(), "three apples and a banana make four");

        bag.remove("apple");
        checkEquals(3, bag.size(), "removing one copy takes one off the size");
        bag.remove("grape");
        checkEquals(3, bag.size(), "removing an absent item leaves the size alone");
        bag.add("cherry");
        checkEquals(4, bag.size(), "adding one copy puts one on the size");
    }

    private static void mergeAddsCountsAndLeavesTheOtherBagUnchanged() {
        Bag<String> bag = bagOf("apple", "apple", "banana");
        Bag<String> other = bagOf("apple", "cherry", "cherry");
        bag.merge(other);

        checkEquals(3, bag.count("apple"), "an item in both bags gets both counts added");
        checkEquals(1, bag.count("banana"), "an item only in this bag keeps its count");
        checkEquals(2, bag.count("cherry"), "an item only in the other bag arrives with its count");
        checkEquals(6, bag.size(), "the merged size is the two sizes added");
        checkEquals(Set.of("apple x1", "cherry x2"), entries(other.toString()),
                "the other bag is left as it was");
    }

    private static void mergeWithAnEmptyBagOnEitherSide() {
        Bag<String> bag = bagOf("apple", "apple");
        bag.merge(new Bag<>());
        checkEquals("[apple x2]", bag.toString(), "merging in an empty bag changes nothing");

        Bag<String> empty = new Bag<>();
        empty.merge(bag);
        checkEquals("[apple x2]", empty.toString(), "an empty bag takes on every copy merged in");
        checkEquals("[apple x2]", bag.toString(), "the bag merged from is left as it was");
    }

    private static void mergeOfABagIntoItselfDoublesEachCount() {
        Bag<String> bag = bagOf("apple", "banana", "apple", "cherry");
        bag.merge(bag);
        checkEquals(4, bag.count("apple"), "two apples become four");
        checkEquals(2, bag.count("banana"), "one banana becomes two");
        checkEquals(2, bag.count("cherry"), "one cherry becomes two");
        checkEquals(8, bag.size(), "the size doubles");
    }

    private static void mergeRejectsANullBag() {
        Bag<String> bag = bagOf("apple");
        checkThrowsNull(() -> bag.merge(null), "otherBag", "merge(null)");
        checkEquals("[apple x1]", bag.toString(), "the rejected merge leaves the bag unchanged");
    }

    private static void distinctKeepsOneCopyOfEachItemAndLeavesTheOriginal() {
        Bag<String> bag = bagOf("apple", "banana", "apple", "cherry", "apple");
        Bag<String> unique = bag.distinct();

        checkEquals(Set.of("apple x1", "banana x1", "cherry x1"), entries(unique.toString()),
                "each item appears once in the distinct bag");
        checkEquals(3, unique.size(), "the distinct size is the number of different items");
        checkEquals(Set.of("apple x3", "banana x1", "cherry x1"), entries(bag.toString()),
                "the original keeps its duplicates");
    }

    private static void distinctOfAnEmptyBagIsEmpty() {
        Bag<String> empty = new Bag<>();
        Bag<String> unique = empty.distinct();
        checkEquals(0, unique.size(), "the distinct bag of an empty bag has size zero");
        check(unique != empty, "distinct returns a new bag even when there is nothing to copy");
    }

    private static void distinctResultIsIndependentOfTheOriginal() {
        Bag<String> bag = bagOf("apple", "apple", "banana");
        Bag<String> unique = bag.distinct();

        unique.add("cherry");
        unique.remove("apple");
        checkEquals(Set.of("apple x2", "banana x1"), entries(bag.toString()),
                "changing the distinct bag leaves the original as it was");

        bag.add("grape");
        bag.remove("banana");
        checkEquals(Set.of("banana x1", "cherry x1"), entries(unique.toString()),
                "changing the original leaves the distinct bag as it was");
    }

    private static void demoShowsSizesTheMergedCountsAndTheDistinctItems() {
        List<String> lines =
                Arrays.asList(captureOutput(() -> BagDemo.main(new String[0])).split(NL));

        checkEquals("  size(): 5", lineAfter(lines, "First bag: "), "the first bag has size 5");
        checkEquals("  size(): 4", lineAfter(lines, "Second bag: "), "the second bag has size 4");
        checkEquals(Set.of("apple x4", "banana x3", "cherry x1", "grape x1"),
                entries(contentsOf(lines, "Merged bag: ")),
                "the merged bag adds the counts of shared items");
        checkEquals("  size(): 9", lineAfter(lines, "Merged bag: "), "the merged bag has size 9");
        checkEquals(Set.of("banana x2", "grape x1", "apple x1"),
                entries(contentsOf(lines, "Second bag after the merge: ")),
                "the second bag is unchanged by the merge");
        checkEquals(Set.of("apple x1", "banana x1", "cherry x1", "grape x1"),
                entries(contentsOf(lines, "Distinct bag: ")),
                "the distinct bag holds one copy of each item");
        checkEquals("  size(): 4", lineAfter(lines, "Distinct bag: "),
                "the distinct bag has size 4");
    }

    private static Bag<String> bagOf(String... items) {
        Bag<String> bag = new Bag<>();
        for (String item : items) {
            bag.add(item);
        }
        return bag;
    }

    /** Splits a printed bag into its entries, so a check can ignore the order HashMap chose. */
    private static Set<String> entries(String printed) {
        return new HashSet<>(Arrays.asList(printed.substring(1, printed.length() - 1).split(", ")));
    }

    /**
     * Finds the demo line that starts with the label and returns what follows the label. A
     * missing line comes back as a marker, so the check reports it instead of throwing.
     */
    private static String contentsOf(List<String> lines, String label) {
        int at = indexOfLabel(lines, label);
        return at < 0 ? "[missing " + label + "line]" : lines.get(at).substring(label.length());
    }

    /** The line the demo prints under a labeled bag, which is where its size goes. */
    private static String lineAfter(List<String> lines, String label) {
        int at = indexOfLabel(lines, label);
        return at < 0 || at + 1 >= lines.size() ? "missing line after " + label : lines.get(at + 1);
    }

    private static int indexOfLabel(List<String> lines, String label) {
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).startsWith(label)) {
                return i;
            }
        }
        return -1;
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

    /**
     * Passes only when the action throws a NullPointerException naming the argument, so a
     * different failure inside the bag can't pass for the null check.
     */
    private static void checkThrowsNull(Runnable action, String argument, String description) {
        try {
            action.run();
            check(false, description, "nothing was thrown");
        } catch (RuntimeException thrown) {
            check(thrown instanceof NullPointerException && argument.equals(thrown.getMessage()),
                    description,
                    "expected NullPointerException \"" + argument + "\", got " + thrown);
        }
    }

    private static void checkEquals(Object expected, Object actual, String description) {
        check(expected.equals(actual), description,
                "expected \"" + expected + "\", got \"" + actual + "\"");
    }

    private static void check(boolean condition, String description) {
        check(condition, description, "");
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
