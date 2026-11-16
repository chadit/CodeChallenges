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
                        "demo shows a count dropping and an item leaving",
                        BagChecks::demoShowsACountDroppingAndAnItemLeaving));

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
        checkThrowsNullItem(() -> bag.add(null), "add(null)");
        checkThrowsNullItem(() -> bag.remove(null), "remove(null)");
        checkThrowsNullItem(() -> bag.contains(null), "contains(null)");
        checkThrowsNullItem(() -> bag.count(null), "count(null)");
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

    private static void demoShowsACountDroppingAndAnItemLeaving() {
        String printed = captureOutput(() -> BagDemo.main(new String[0]));
        List<String> afterRemoval = Arrays.asList(printed.split("Removed", 2)[1].split(NL));

        check(printed.contains("  count(apple): 3" + NL), "apple starts with three copies");
        check(afterRemoval.contains("  count(apple): 2"), "after removal apple has two copies");
        check(afterRemoval.contains("  contains(apple): true"), "after removal apple is still in");
        check(afterRemoval.contains("  contains(cherry): false"), "after removal cherry is gone");
        check(afterRemoval.contains("  count(cherry): 0"), "after removal cherry counts zero");
        check(afterRemoval.contains("  count(grape): 0"), "an item never added counts zero");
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
     * Passes only when the action throws a NullPointerException naming the item, so a different
     * failure inside the bag can't pass for the null check.
     */
    private static void checkThrowsNullItem(Runnable action, String description) {
        try {
            action.run();
            check(false, description, "nothing was thrown");
        } catch (RuntimeException thrown) {
            check(thrown instanceof NullPointerException && "item".equals(thrown.getMessage()),
                    description, "expected NullPointerException \"item\", got " + thrown);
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
