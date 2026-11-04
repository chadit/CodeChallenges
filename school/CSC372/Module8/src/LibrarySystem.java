import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * A menu-driven library at the terminal: add books, lend them out, take them back, search them by
 * title, and list them. The user types one answer per line. A number or text that can't be used
 * gets a message and the same prompt again, and an option off the menu gets a message and the menu
 * again, so a mistake never ends the program.
 */
public final class LibrarySystem {

    private final Scanner in;

    private final Inventory inventory = new Inventory();

    private LibrarySystem(Scanner in) {
        this.in = in;
    }

    /**
     * Runs the menu on the terminal, and exits non-zero when the input ends before Exit is chosen.
     *
     * @param args command-line arguments, which aren't used
     */
    public static void main(String[] args) {
        try (Scanner in = new Scanner(System.in)) {
            if (!run(in)) {
                System.exit(1);
            }
        }
    }

    /**
     * Shows the menu and carries out choices, starting from an empty library, until the user
     * chooses Exit.
     *
     * @param in where the user's answers come from, one per line
     * @return whether the user chose Exit; false means the input ended first
     */
    static boolean run(Scanner in) {
        LibrarySystem library = new LibrarySystem(in);
        try {
            while (library.handle(library.askChoice())) {
                System.out.println();
            }

            return true;
        } catch (NoSuchElementException endOfInput) {
            // The input can run out at any prompt, including halfway through adding a book.
            // Catching it once here keeps every operation free of end-of-input checks.
            System.out.println();
            System.out.println("Input ended before Exit was chosen.");
            return false;
        }
    }

    private String askChoice() {
        System.out.println("1. Add Book       3. Return Book        5. Print All Books");
        System.out.println("2. Borrow Book    4. Search by Title    6. Exit");
        return ask("your choice");
    }

    /**
     * Carries out one menu choice. The choice is matched as text, so letters and numbers outside
     * the menu reach the same message.
     *
     * @return false once the user chooses Exit
     */
    private boolean handle(String choice) {
        switch (choice) {
            case "1" -> addBook();
            case "2" -> borrowBook(askNumber("book id"));
            case "3" -> returnBook(askNumber("book id"));
            case "4" -> searchByTitle();
            case "5" -> printAll();
            case "6" -> {
                System.out.println("Exiting the program. Goodbye!");
                return false;
            }
            default -> System.out.println(
                    "Invalid option \"" + choice + "\". Choose a number from 1 to 6.");
        }

        return true;
    }

    /** Checks the id before asking for the rest, so a taken id doesn't waste four more answers. */
    private void addBook() {
        int id = askNumber("book id");
        if (inventory.hasBook(id)) {
            System.out.println(
                    "Book not added. A book with id " + id + " is already in the library.");
            return;
        }

        String title = askText("title");
        String author = askText("author");
        String isbn = askText("ISBN");
        int pages = askNumber("number of pages");
        inventory.addBook(id, title, author, isbn, pages);
        System.out.println("Book added to the library.");
    }

    private void borrowBook(int id) {
        String message = switch (inventory.borrowBook(id)) {
            case BORROWED -> "Book successfully borrowed.";
            case ALREADY_BORROWED -> "Book " + id + " is already borrowed.";
            case NOT_FOUND -> noSuchBook(id);
        };
        System.out.println(message);
    }

    private void returnBook(int id) {
        String message = switch (inventory.returnBook(id)) {
            case RETURNED -> "Book successfully returned.";
            case NOT_FOUND -> noSuchBook(id);
            case NOT_BORROWED -> "Book " + id + " is not borrowed, so it can't be returned.";
            case NOTHING_BORROWED -> "No books are borrowed, so there is nothing to return.";
        };
        System.out.println(message);
    }

    /** Borrow and return both report an unknown id, and should say it the same way. */
    private static String noSuchBook(int id) {
        return "No book with id " + id + " is in the library.";
    }

    private void searchByTitle() {
        String title = ask("a title to search");
        List<Book> matches = inventory.searchByTitle(title);
        if (matches.isEmpty()) {
            System.out.println("No matching book found.");
            return;
        }

        System.out.println("Books matching \"" + title + "\":");
        matches.forEach(Book::printBookInfo);
    }

    private void printAll() {
        if (inventory.getMainInventoryCount() == 0) {
            System.out.println("No books are available in the library.");
            return;
        }

        System.out.println("Books available in the library:");
        inventory.printAll();
    }

    /**
     * Prompts and reads one answer with the spaces around it dropped.
     *
     * @param what the thing being asked for, completing the prompt "Enter ...: "
     * @throws NoSuchElementException when the input has ended, which run handles
     */
    private String ask(String what) {
        System.out.print("Enter " + what + ": ");
        return in.nextLine().trim();
    }

    /**
     * Prompts until the answer is not blank. The retry is a loop rather than a return to the menu,
     * so a slip halfway through adding a book doesn't throw away the answers before it.
     *
     * @param what the text being asked for, used in the prompt and in the error message
     */
    private String askText(String what) {
        String answer = ask(what);
        while (answer.isEmpty()) {
            System.out.println("The " + what + " must not be blank.");
            answer = ask(what);
        }

        return answer;
    }

    /**
     * Prompts until the answer is a whole number of at least 1, since neither an id nor a page
     * count makes sense below that. Text, decimals, and numbers too large for an int get the same
     * message as 0 or a negative, because it names the whole range that is accepted.
     *
     * @param what the number being asked for, used in the prompt and in the error message
     */
    private int askNumber(String what) {
        while (true) {
            String answer = ask(what);
            int number = wholeNumberOrZero(answer);
            if (number >= 1) {
                return number;
            }

            System.out.println("The " + what + " must be a whole number from 1 to "
                    + Integer.MAX_VALUE + ", not \"" + answer + "\".");
        }
    }

    /** Reads text that isn't a whole number int can hold as 0, which askNumber already rejects. */
    private static int wholeNumberOrZero(String answer) {
        try {
            return Integer.parseInt(answer);
        } catch (NumberFormatException notAWholeNumber) {
            return 0;
        }
    }
}
