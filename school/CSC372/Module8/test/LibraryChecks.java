import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;

/**
 * Checks the books, the inventory, and the menu around them without a test framework, since the
 * coursework build is plain javac. Run with "make test"; a non-zero exit code means at least one
 * check failed.
 */
public final class LibraryChecks {

    private static final String NL = System.lineSeparator();

    /** What the program prints before every choice. */
    private static final String MENU =
            "1. Add Book       3. Return Book        5. Print All Books" + NL
            + "2. Borrow Book    4. Search by Title    6. Exit" + NL
            + "Enter your choice: ";

    private static final String ADD_PROMPTS = "Enter book id: Enter title: Enter author: "
            + "Enter ISBN: Enter number of pages: ";

    private static final String ADD_DUNE = "1\n1\nDune\nFrank Herbert\n9780441013593\n412\n";

    private static final String DUNE_INFO =
            "Id: 1 | Title: Dune | Author: Frank Herbert | ISBN: 9780441013593 | Pages: 412";

    private static final String MESSIAH_INFO =
            "Id: 2 | Title: Dune Messiah | Author: Frank Herbert | ISBN: 9780441172696 "
                    + "| Pages: 331";

    private static final String HOBBIT_INFO =
            "Id: 3 | Title: The Hobbit | Author: J.R.R. Tolkien | ISBN: 054792822X | Pages: 300";

    private static final String GOODBYE = "Exiting the program. Goodbye!";

    private static final String NOT_A_WHOLE_NUMBER =
            " must be a whole number from 1 to 2147483647, not ";

    /** Number of failed checks, used for the exit code. */
    private static int failures = 0;

    /** Number of check methods that ended early by throwing, also used for the exit code. */
    private static int aborted = 0;

    /** A check paired with the name the report uses when it throws. */
    private record NamedCheck(String name, Runnable body) {}

    /** What one run printed, and whether it reached Exit. */
    private record Session(boolean completed, String printed) {}

    private LibraryChecks() {}

    /**
     * Runs every check and exits non-zero when any fail or throw.
     *
     * @param args command-line arguments, which aren't used
     */
    public static void main(String[] args) {
        List<NamedCheck> checks = List.of(
                new NamedCheck(
                        "default book starts empty and setters change every field",
                        LibraryChecks::defaultBookStartsEmptyAndSettersChangeEveryField),
                new NamedCheck(
                        "book constructor keeps every detail",
                        LibraryChecks::bookConstructorKeepsEveryDetail),
                new NamedCheck(
                        "printBookInfo prints one labeled line",
                        LibraryChecks::printBookInfoPrintsOneLabeledLine),
                new NamedCheck(
                        "addBook grows the main inventory",
                        LibraryChecks::addBookGrowsTheMainInventory),
                new NamedCheck(
                        "addBook rejects a duplicate id and a null title, which hasBook sees",
                        LibraryChecks::addBookRejectsADuplicateIdAndANullTitle),
                new NamedCheck(
                        "borrowBook moves the book and reports why it could not",
                        LibraryChecks::borrowBookMovesTheBookAndReportsWhyItCouldNot),
                new NamedCheck(
                        "returnBook moves the book back and reports why it could not",
                        LibraryChecks::returnBookMovesTheBookBackAndReportsWhyItCouldNot),
                new NamedCheck(
                        "searchByTitle matches part of a title ignoring case",
                        LibraryChecks::searchByTitleMatchesPartOfATitleIgnoringCase),
                new NamedCheck(
                        "printAll prints every shelved book and nothing for an empty shelf",
                        LibraryChecks::printAllPrintsEveryShelvedBookAndNothingForAnEmptyShelf),
                new NamedCheck(
                        "run carries out a full session",
                        LibraryChecks::runCarriesOutAFullSession),
                new NamedCheck(
                        "run reports a borrow of an unknown or lent-out book",
                        LibraryChecks::runReportsABorrowOfAnUnknownOrLentOutBook),
                new NamedCheck(
                        "run reports a return with nothing lent out or of the wrong book",
                        LibraryChecks::runReportsAReturnWithNothingLentOutOrOfTheWrongBook),
                new NamedCheck(
                        "run reports an empty library and a search with no match",
                        LibraryChecks::runReportsAnEmptyLibraryAndASearchWithNoMatch),
                new NamedCheck(
                        "run shows the menu again after an invalid option",
                        LibraryChecks::runShowsTheMenuAgainAfterAnInvalidOption),
                new NamedCheck(
                        "run asks again for an id that is not a whole number from 1",
                        LibraryChecks::runAsksAgainForAnIdThatIsNotAWholeNumberFromOne),
                new NamedCheck(
                        "run asks again for pages that are not a whole number from 1",
                        LibraryChecks::runAsksAgainForPagesThatAreNotAWholeNumberFromOne),
                new NamedCheck(
                        "run asks again for blank text",
                        LibraryChecks::runAsksAgainForBlankText),
                new NamedCheck(
                        "run rejects a duplicate id before asking for the title",
                        LibraryChecks::runRejectsADuplicateIdBeforeAskingForTheTitle),
                new NamedCheck(
                        "run stops when the input ends early",
                        LibraryChecks::runStopsWhenTheInputEndsEarly),
                new NamedCheck(
                        "main reads the terminal and runs a complete session",
                        LibraryChecks::mainReadsTheTerminalAndRunsACompleteSession));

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

    private static void defaultBookStartsEmptyAndSettersChangeEveryField() {
        Book book = new Book();
        checkEquals("0 null null null 0", details(book), "default book has zeros and nulls");

        book.setId(9);
        book.setTitle("Emma");
        book.setAuthor("Jane Austen");
        book.setIsbn("0141439580");
        book.setPages(474);
        checkEquals("9 Emma Jane Austen 0141439580 474", details(book),
                "every setter changes its field, and the ISBN keeps its leading zero");
    }

    private static void bookConstructorKeepsEveryDetail() {
        Book book = new Book(3, "The Hobbit", "J.R.R. Tolkien", "054792822X", 300);
        checkEquals("3 The Hobbit J.R.R. Tolkien 054792822X 300", details(book),
                "getters return what the constructor was given, including an ISBN ending in X");
    }

    private static void printBookInfoPrintsOneLabeledLine() {
        Book book = new Book(1, "Dune", "Frank Herbert", "9780441013593", 412);
        checkEquals(lines(DUNE_INFO), captureOutput(book::printBookInfo), "a filled-in book");
        checkEquals(
                lines("Id: 0 | Title: null | Author: null | ISBN: null | Pages: 0"),
                captureOutput(new Book()::printBookInfo),
                "a default book");
    }

    private static void addBookGrowsTheMainInventory() {
        Inventory inventory = new Inventory();
        checkEquals(0, inventory.getMainInventoryCount(), "a new inventory is empty");

        addSampleBooks(inventory);
        checkEquals(3, inventory.getMainInventoryCount(), "three books added");
        checkEquals(0, inventory.getBorrowedCount(), "adding lends nothing out");
        checkEquals(lines(DUNE_INFO, MESSIAH_INFO, HOBBIT_INFO), captureOutput(inventory::printAll),
                "added books keep the details they were given, in the order added");
    }

    private static void addBookRejectsADuplicateIdAndANullTitle() {
        Inventory inventory = new Inventory();
        addSampleBooks(inventory);
        checkThrows(IllegalArgumentException.class,
                "A book with id 1 is already in the library.",
                () -> inventory.addBook(1, "Other", "Someone", "1", 1),
                "an id already on the shelf");

        inventory.borrowBook(2);
        checkThrows(IllegalArgumentException.class,
                "A book with id 2 is already in the library.",
                () -> inventory.addBook(2, "Other", "Someone", "1", 1),
                "an id that is lent out");

        checkThrows(NullPointerException.class, "title",
                () -> inventory.addBook(4, null, "Someone", "1", 1),
                "a null title");

        checkEquals(2, inventory.getMainInventoryCount(), "rejected books never reach the shelf");
        checkEquals(1, inventory.getBorrowedCount(), "rejected books never reach the lent list");

        check(inventory.hasBook(1), "hasBook finds a shelved book");
        check(inventory.hasBook(2), "hasBook finds a lent-out book");
        check(!inventory.hasBook(4), "hasBook finds no book for an unused id");
    }

    private static void borrowBookMovesTheBookAndReportsWhyItCouldNot() {
        Inventory inventory = new Inventory();
        addSampleBooks(inventory);

        checkEquals(Inventory.BorrowResult.BORROWED, inventory.borrowBook(2),
                "borrow a shelved book");
        checkEquals(2, inventory.getMainInventoryCount(), "the shelf loses the borrowed book");
        checkEquals(1, inventory.getBorrowedCount(), "the lent list gains the borrowed book");
        checkEquals(lines(DUNE_INFO, HOBBIT_INFO), captureOutput(inventory::printAll),
                "printAll leaves out the borrowed book");

        checkEquals(Inventory.BorrowResult.ALREADY_BORROWED, inventory.borrowBook(2),
                "borrow the same book again");
        checkEquals(Inventory.BorrowResult.NOT_FOUND, inventory.borrowBook(99),
                "borrow an id the library doesn't have");
        checkEquals(1, inventory.getBorrowedCount(), "failed borrows lend nothing more out");
    }

    private static void returnBookMovesTheBookBackAndReportsWhyItCouldNot() {
        Inventory inventory = new Inventory();
        addSampleBooks(inventory);
        checkEquals(Inventory.ReturnResult.NOTHING_BORROWED, inventory.returnBook(1),
                "return when nothing is lent out");

        inventory.borrowBook(1);
        checkEquals(Inventory.ReturnResult.NOT_BORROWED, inventory.returnBook(2),
                "return a shelved book while another is lent out");
        checkEquals(Inventory.ReturnResult.NOT_FOUND, inventory.returnBook(99),
                "return an id the library doesn't have while a book is lent out");

        checkEquals(Inventory.ReturnResult.RETURNED, inventory.returnBook(1),
                "return the lent book");
        checkEquals(3, inventory.getMainInventoryCount(), "the shelf gets the book back");
        checkEquals(0, inventory.getBorrowedCount(), "nothing is lent out after the return");
        checkEquals(lines(MESSIAH_INFO, HOBBIT_INFO, DUNE_INFO), captureOutput(inventory::printAll),
                "a returned book goes after the books already on the shelf");
        checkEquals(Inventory.ReturnResult.NOTHING_BORROWED, inventory.returnBook(1),
                "return the same book twice");
    }

    private static void searchByTitleMatchesPartOfATitleIgnoringCase() {
        Inventory inventory = new Inventory();
        addSampleBooks(inventory);

        checkEquals(List.of(1, 2), ids(inventory.searchByTitle("dUnE")),
                "mixed-case text matches both Dune titles in shelf order");
        checkEquals(List.of(3), ids(inventory.searchByTitle("HOBB")), "part of a later word");
        checkEquals(List.of(2), ids(inventory.searchByTitle("e m")), "text spanning two words");
        checkEquals(List.of(), ids(inventory.searchByTitle("Emma")), "no match is an empty list");
        checkEquals(List.of(1, 2, 3), ids(inventory.searchByTitle("")), "empty text matches all");

        inventory.borrowBook(1);
        checkEquals(List.of(2), ids(inventory.searchByTitle("dune")),
                "a lent-out book is not found");
    }

    private static void printAllPrintsEveryShelvedBookAndNothingForAnEmptyShelf() {
        Inventory inventory = new Inventory();
        checkEquals("", captureOutput(inventory::printAll), "an empty shelf prints nothing");

        inventory.addBook(1, "Dune", "Frank Herbert", "9780441013593", 412);
        checkEquals(lines(DUNE_INFO), captureOutput(inventory::printAll), "one book");
    }

    private static void runCarriesOutAFullSession() {
        Session session = runWith(ADD_DUNE
                + "1\n2\nDune Messiah\nFrank Herbert\n9780441172696\n331\n"
                + "5\n2\n1\n5\n4\nmessiah\n3\n1\n5\n6\n");

        check(session.completed(), "run reports that the user chose Exit");
        checkEquals(
                transcript(
                        turn(ADD_PROMPTS + "Book added to the library."),
                        turn(ADD_PROMPTS + "Book added to the library."),
                        turn("Books available in the library:", DUNE_INFO, MESSIAH_INFO),
                        turn("Enter book id: Book successfully borrowed."),
                        turn("Books available in the library:", MESSIAH_INFO),
                        turn("Enter a title to search: Books matching \"messiah\":", MESSIAH_INFO),
                        turn("Enter book id: Book successfully returned."),
                        turn("Books available in the library:", MESSIAH_INFO, DUNE_INFO),
                        turn(GOODBYE)),
                session.printed(),
                "transcript of add, print, borrow, search, return, and exit");
    }

    private static void runReportsABorrowOfAnUnknownOrLentOutBook() {
        Session session = runWith(ADD_DUNE + "2\n7\n2\n1\n2\n1\n6\n");

        check(session.completed(), "run keeps going after failed borrows");
        checkEquals(
                transcript(
                        turn(ADD_PROMPTS + "Book added to the library."),
                        turn("Enter book id: No book with id 7 is in the library."),
                        turn("Enter book id: Book successfully borrowed."),
                        turn("Enter book id: Book 1 is already borrowed."),
                        turn(GOODBYE)),
                session.printed(),
                "transcript of borrowing an unknown id, then the same book twice");
    }

    private static void runReportsAReturnWithNothingLentOutOrOfTheWrongBook() {
        Session session = runWith(ADD_DUNE
                + "1\n2\nDune Messiah\nFrank Herbert\n9780441172696\n331\n"
                + "3\n1\n2\n1\n3\n2\n3\n99\n3\n1\n6\n");

        check(session.completed(), "run keeps going after failed returns");
        checkEquals(
                transcript(
                        turn(ADD_PROMPTS + "Book added to the library."),
                        turn(ADD_PROMPTS + "Book added to the library."),
                        turn("Enter book id: "
                                + "No books are borrowed, so there is nothing to return."),
                        turn("Enter book id: Book successfully borrowed."),
                        turn("Enter book id: Book 2 is not borrowed, so it can't be returned."),
                        turn("Enter book id: No book with id 99 is in the library."),
                        turn("Enter book id: Book successfully returned."),
                        turn(GOODBYE)),
                session.printed(),
                "transcript of returns with nothing out, of a shelved book, of an unknown id, "
                        + "then of the lent one");
    }

    private static void runReportsAnEmptyLibraryAndASearchWithNoMatch() {
        Session session = runWith("5\n4\nDune\n" + ADD_DUNE + "4\nEmma\n2\n1\n4\ndune\n5\n6\n");

        check(session.completed(), "run keeps going after empty results");
        checkEquals(
                transcript(
                        turn("No books are available in the library."),
                        turn("Enter a title to search: No matching book found."),
                        turn(ADD_PROMPTS + "Book added to the library."),
                        turn("Enter a title to search: No matching book found."),
                        turn("Enter book id: Book successfully borrowed."),
                        turn("Enter a title to search: No matching book found."),
                        turn("No books are available in the library."),
                        turn(GOODBYE)),
                session.printed(),
                "transcript of an empty library, a missed search, and a lent-out match");
    }

    private static void runShowsTheMenuAgainAfterAnInvalidOption() {
        Session session = runWith("9\nabc\n\n0\n 6 \n");

        check(session.completed(), "run reaches Exit after invalid options");
        checkEquals(
                transcript(
                        turn("Invalid option \"9\". Choose a number from 1 to 6."),
                        turn("Invalid option \"abc\". Choose a number from 1 to 6."),
                        turn("Invalid option \"\". Choose a number from 1 to 6."),
                        turn("Invalid option \"0\". Choose a number from 1 to 6."),
                        turn(GOODBYE)),
                session.printed(),
                "transcript of an option off the menu, letters, a blank, zero, then a padded 6");
    }

    private static void runAsksAgainForAnIdThatIsNotAWholeNumberFromOne() {
        Session session = runWith("1\none\n0\n-3\n1.5\n99999999999\n1\nDune\nFrank Herbert\n"
                + "9780441013593\n412\n2\n\n1\n3\nx\n1\n6\n");

        check(session.completed(), "run keeps going after ids that are not whole numbers from 1");
        checkEquals(
                transcript(
                        turn(idError("one"), idError("0"), idError("-3"), idError("1.5"),
                                idError("99999999999"), ADD_PROMPTS + "Book added to the library."),
                        turn(idError(""), "Enter book id: Book successfully borrowed."),
                        turn(idError("x"), "Enter book id: Book successfully returned."),
                        turn(GOODBYE)),
                session.printed(),
                "transcript of text, zero, a negative, a decimal, and an int overflow as ids");
    }

    private static void runAsksAgainForPagesThatAreNotAWholeNumberFromOne() {
        Session session = runWith("1\n1\nDune\nFrank Herbert\n9780441013593\nmany\n0\n-5\n412\n"
                + "5\n6\n");

        String pagesPrompt = "Enter number of pages: The number of pages" + NOT_A_WHOLE_NUMBER;
        check(session.completed(), "run keeps going after page counts that are not whole numbers");
        checkEquals(
                transcript(
                        turn(ADD_PROMPTS + "The number of pages" + NOT_A_WHOLE_NUMBER + "\"many\".",
                                pagesPrompt + "\"0\".",
                                pagesPrompt + "\"-5\".",
                                "Enter number of pages: Book added to the library."),
                        turn("Books available in the library:", DUNE_INFO),
                        turn(GOODBYE)),
                session.printed(),
                "transcript of text, zero, and a negative page count before a good one");
    }

    private static void runAsksAgainForBlankText() {
        Session session = runWith("1\n1\n\n   \nDune\n\nFrank Herbert\n\n9780441013593\n412\n"
                + "5\n6\n");

        check(session.completed(), "run keeps going after blank text");
        checkEquals(
                transcript(
                        turn("Enter book id: Enter title: The title must not be blank.",
                                "Enter title: The title must not be blank.",
                                "Enter title: Enter author: The author must not be blank.",
                                "Enter author: Enter ISBN: The ISBN must not be blank.",
                                "Enter ISBN: Enter number of pages: Book added to the library."),
                        turn("Books available in the library:", DUNE_INFO),
                        turn(GOODBYE)),
                session.printed(),
                "transcript of a blank and an all-spaces title, then a blank author and ISBN");
    }

    private static void runRejectsADuplicateIdBeforeAskingForTheTitle() {
        Session session = runWith(ADD_DUNE + "1\n1\n5\n6\n");

        check(session.completed(), "run keeps going after a duplicate id");
        checkEquals(
                transcript(
                        turn(ADD_PROMPTS + "Book added to the library."),
                        turn("Enter book id: "
                                + "Book not added. A book with id 1 is already in the library."),
                        turn("Books available in the library:", DUNE_INFO),
                        turn(GOODBYE)),
                session.printed(),
                "transcript of a second book with the first one's id, stopped at the id");
    }

    private static void runStopsWhenTheInputEndsEarly() {
        String ended = lines("", "Input ended before Exit was chosen.");

        Session atMenu = runWith(ADD_DUNE);
        check(!atMenu.completed(), "run reports no Exit when input ends at the menu");
        checkEquals(
                transcript(turn(ADD_PROMPTS + "Book added to the library."), MENU + ended),
                atMenu.printed(),
                "transcript of input that ends at the menu");

        Session midAdd = runWith("1\n4\nEmma");
        check(!midAdd.completed(), "run reports no Exit when input ends while adding a book");
        checkEquals(
                MENU + "Enter book id: Enter title: Enter author: " + ended,
                midAdd.printed(),
                "transcript of input that ends halfway through adding a book");

        Session midRetry = runWith("2\nabc");
        check(!midRetry.completed(), "run reports no Exit when input ends while asking again");
        checkEquals(
                MENU + idError("abc") + NL + "Enter book id: " + ended,
                midRetry.printed(),
                "transcript of input that ends right after a rejected id");

        Session empty = runWith("");
        check(!empty.completed(), "run reports no Exit for empty input");
        checkEquals(MENU + ended, empty.printed(), "transcript of empty input");
    }

    private static void mainReadsTheTerminalAndRunsACompleteSession() {
        String printed = mainWith(ADD_DUNE + "5\n6\n");

        checkEquals(
                transcript(
                        turn(ADD_PROMPTS + "Book added to the library."),
                        turn("Books available in the library:", DUNE_INFO),
                        turn(GOODBYE)),
                printed,
                "main transcript");
    }

    /** The book id prompt followed by the message for a rejected answer. */
    private static String idError(String answer) {
        return "Enter book id: The book id" + NOT_A_WHOLE_NUMBER + "\"" + answer + "\".";
    }

    /** Shelves the three books the *_INFO constants describe, with ids 1 to 3. */
    private static void addSampleBooks(Inventory inventory) {
        inventory.addBook(1, "Dune", "Frank Herbert", "9780441013593", 412);
        inventory.addBook(2, "Dune Messiah", "Frank Herbert", "9780441172696", 331);
        inventory.addBook(3, "The Hobbit", "J.R.R. Tolkien", "054792822X", 300);
    }

    /** Reads every field through its getter, so one comparison covers all five. */
    private static String details(Book book) {
        return book.getId() + " " + book.getTitle() + " " + book.getAuthor() + " "
                + book.getIsbn() + " " + book.getPages();
    }

    private static List<Integer> ids(List<Book> books) {
        return books.stream().map(Book::getId).toList();
    }

    /** What one pass through the menu prints: the menu, then the choice's own lines. */
    private static String turn(String... printed) {
        return MENU + lines(printed);
    }

    /** Joins turns with the blank line the program prints between them. */
    private static String transcript(String... turns) {
        return String.join(NL, turns);
    }

    /** Runs the menu against typed text instead of the keyboard. */
    private static Session runWith(String typed) {
        // A lambda can't assign a captured local, but it can write an element of a captured array.
        boolean[] completed = new boolean[1];
        String printed = captureOutput(() -> {
            try (Scanner in = new Scanner(typed)) {
                completed[0] = LibrarySystem.run(in);
            }
        });

        return new Session(completed[0], printed);
    }

    /**
     * Runs main with the typed text as standard input. Only a complete session is safe here, since
     * main exits the JVM when the input ends early.
     */
    private static String mainWith(String typed) {
        InputStream original = System.in;
        try {
            System.setIn(new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8)));
            return captureOutput(() -> LibrarySystem.main(new String[0]));
        } finally {
            System.setIn(original);
        }
    }

    /** Joins lines with the platform separator, matching what println produces. */
    private static String lines(String... text) {
        return String.join(NL, text) + NL;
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
     * Passes only when the action throws exactly the expected type with the expected message, so a
     * different failure inside the action can't pass for the one the check is about.
     */
    private static void checkThrows(Class<? extends RuntimeException> expected, String message,
            Runnable action, String description) {
        try {
            action.run();
            check(false, description, "nothing was thrown");
        } catch (RuntimeException thrown) {
            check(thrown.getClass() == expected && message.equals(thrown.getMessage()), description,
                    "expected " + expected.getSimpleName() + " \"" + message + "\", got " + thrown);
        }
    }

    private static void checkEquals(Object expected, Object actual, String description) {
        check(expected.equals(actual), description,
                "expected \"" + expected + "\", got \"" + actual + "\"");
    }

    private static void check(boolean condition, String description) {
        check(condition, description, "");
    }

    /**
     * Prints PASS or FAIL and counts failures for the exit code. The detail is shown only on FAIL,
     * because the transcript expectations span several lines and would bury the PASS list.
     */
    private static void check(boolean condition, String description, String detail) {
        if (condition) {
            System.out.println("PASS: " + description);
            return;
        }

        failures++;
        System.out.println("FAIL: " + description + (detail.isEmpty() ? "" : " (" + detail + ")"));
    }
}
