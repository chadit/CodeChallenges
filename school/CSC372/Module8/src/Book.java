/**
 * One book in the library. The assignment asks for a setter on every field, so a book can change
 * after it is created. The inventory hands out the same objects it stores, so calling a setter on
 * a book the inventory returned changes the stored book.
 */
public final class Book {

    private int id;
    private String title;
    private String author;
    private String isbn;
    private int pages;

    /**
     * Creates a book with no details yet: the numbers are 0 and the text fields are null until a
     * setter fills them in.
     */
    public Book() {}

    /**
     * Creates a book with every detail filled in. The values are stored as given without checks;
     * Inventory.addBook is where an id is checked against the other books.
     *
     * @param isbn kept as text, because an ISBN can start with 0 and an ISBN-10 can end in X
     */
    public Book(int id, String title, String author, String isbn, int pages) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.isbn = isbn;
        this.pages = pages;
    }

    /** @return the number that tells this book apart from every other book in the library */
    public int getId() {
        return id;
    }

    /**
     * Changes the id without checking it. The inventory checks ids only when a book is added, so
     * changing the id of a book already in it can leave two books with the same id.
     */
    public void setId(int id) {
        this.id = id;
    }

    /** @return the title, or null for a book made with the default constructor */
    public String getTitle() {
        return title;
    }

    /** Changes the title searches match against; a book in an inventory needs a non-null one. */
    public void setTitle(String title) {
        this.title = title;
    }

    /** @return the author, or null for a book made with the default constructor */
    public String getAuthor() {
        return author;
    }

    /** Changes the author; any text, null included, is stored as given. */
    public void setAuthor(String author) {
        this.author = author;
    }

    /** @return the ISBN as typed, or null for a book made with the default constructor */
    public String getIsbn() {
        return isbn;
    }

    /** @param isbn kept as text so leading zeros and a trailing X survive */
    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    /** @return the number of pages, or 0 for a book made with the default constructor */
    public int getPages() {
        return pages;
    }

    /** Changes the page count; any number, 0 or less included, is stored as given. */
    public void setPages(int pages) {
        this.pages = pages;
    }

    /** Prints the book on one line, so a list of books reads as one book per line. */
    public void printBookInfo() {
        System.out.printf("Id: %d | Title: %s | Author: %s | ISBN: %s | Pages: %d%n",
                id, title, author, isbn, pages);
    }
}
