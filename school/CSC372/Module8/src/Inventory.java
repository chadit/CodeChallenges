import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * The library's books, split into the ones on the shelf and the ones lent out. Borrowing and
 * returning move a book between the two lists, so a book is always in exactly one of them. Only
 * printAll prints. Borrowing, returning, and searching report through return values, so the menu
 * decides what the user reads, and addBook throws when its id is already taken.
 */
public final class Inventory {

    /** How a borrow ended, so the menu can tell an unknown id from a book that is already out. */
    public enum BorrowResult {
        BORROWED,
        NOT_FOUND,
        ALREADY_BORROWED
    }

    /**
     * How a return ended, so the menu can tell an unknown id, a book still on the shelf, and a
     * library with nothing lent out apart.
     */
    public enum ReturnResult {
        RETURNED,
        NOT_FOUND,
        NOT_BORROWED,
        NOTHING_BORROWED
    }

    private final List<Book> mainInventory = new ArrayList<>();
    private final List<Book> borrowedBooks = new ArrayList<>();

    /**
     * Creates a book from the details and puts it on the shelf. The author, ISBN, and page count
     * are stored as given.
     *
     * @param id must not belong to any book in the library, on the shelf or lent out
     * @param title must not be null, since title searches read it
     * @throws IllegalArgumentException when a book with the same id is already in the library
     */
    public void addBook(int id, String title, String author, String isbn, int pages) {
        Objects.requireNonNull(title, "title");
        if (hasBook(id)) {
            throw new IllegalArgumentException(
                    "A book with id " + id + " is already in the library.");
        }

        mainInventory.add(new Book(id, title, author, isbn, pages));
    }

    /**
     * Lends out the book with this id, moving it off the shelf.
     *
     * @param id the book to lend
     * @return BORROWED when it moved, ALREADY_BORROWED when it is lent out, NOT_FOUND otherwise
     */
    public BorrowResult borrowBook(int id) {
        if (move(id, mainInventory, borrowedBooks)) {
            return BorrowResult.BORROWED;
        }

        return findById(borrowedBooks, id).isPresent()
                ? BorrowResult.ALREADY_BORROWED
                : BorrowResult.NOT_FOUND;
    }

    /**
     * Puts the lent-out book with this id back on the shelf, after any books already there.
     *
     * @param id the book coming back
     * @return RETURNED when it moved, NOTHING_BORROWED when no book is lent out, NOT_BORROWED when
     *     the book is on the shelf, and NOT_FOUND when the library doesn't have it
     */
    public ReturnResult returnBook(int id) {
        if (getBorrowedCount() == 0) {
            return ReturnResult.NOTHING_BORROWED;
        }

        if (move(id, borrowedBooks, mainInventory)) {
            return ReturnResult.RETURNED;
        }

        return findById(mainInventory, id).isPresent()
                ? ReturnResult.NOT_BORROWED
                : ReturnResult.NOT_FOUND;
    }

    /**
     * Tells whether the id belongs to a book in the library. Lent-out books count too, or a
     * returned book could come back to find its id taken.
     *
     * @return true when the book is on the shelf or lent out
     */
    public boolean hasBook(int id) {
        return findById(mainInventory, id).isPresent() || findById(borrowedBooks, id).isPresent();
    }

    /** Prints every book on the shelf, one per line, in the order they were added or returned. */
    public void printAll() {
        for (Book book : mainInventory) {
            book.printBookInfo();
        }
    }

    /**
     * Finds the books on the shelf whose title contains the text, ignoring case. Lent-out books
     * are left out because nobody can borrow them right now. Empty text matches every book.
     *
     * @param title all or part of a title; must not be null
     * @return the matches in shelf order, as a list the caller can't change
     */
    public List<Book> searchByTitle(String title) {
        String wanted = Objects.requireNonNull(title, "title").toLowerCase(Locale.ROOT);
        return mainInventory.stream()
                .filter(book -> book.getTitle().toLowerCase(Locale.ROOT).contains(wanted))
                .toList();
    }

    /** @return how many books are on the shelf, so the menu can say when it has nothing to list */
    public int getMainInventoryCount() {
        return mainInventory.size();
    }

    /** @return how many books are lent out, so a return can tell when nothing is out at all */
    public int getBorrowedCount() {
        return borrowedBooks.size();
    }

    /** Moves the book with this id between the lists, and reports whether it was in the first. */
    private static boolean move(int id, List<Book> from, List<Book> to) {
        Optional<Book> book = findById(from, id);
        if (book.isEmpty()) {
            return false;
        }

        from.remove(book.get());
        to.add(book.get());
        return true;
    }

    private static Optional<Book> findById(List<Book> books, int id) {
        return books.stream().filter(book -> book.getId() == id).findFirst();
    }
}
