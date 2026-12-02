# Item 4: How to Effectively Shape the `@ManyToMany` Association

A bidirectional `@ManyToMany` relies on a hidden junction table containing foreign keys to both parent tables.

## Best Practices

* **Designate an Owner:** Define one entity as the owning side and mark the other side with `mappedBy` so Hibernate does not generate two separate junction tables.
* **Prefer `Set` over `List`:** Map collections on both sides as `java.util.Set` (`HashSet`) instead of `List`.
* **Synchronize Both Sides:** Provide `add*()` and `remove*()` helper methods on the primary entity manipulated by your business logic.
* **Avoid `CascadeType.ALL` and `CascadeType.REMOVE`:** Cascading deletes in `@ManyToMany` removes shared target entities rather than just the link row; restrict cascades to `{CascadeType.PERSIST, CascadeType.MERGE}`.
* **Configure `@JoinTable`:** Explicitly define the junction table name and join columns using `@JoinTable` on the owning side.
* **Maintain `LAZY` Fetching & Safe Overrides:** Keep the default `FetchType.LAZY`, override `equals()` and `hashCode()` on **both** entities, and exclude collections from `toString()`.

## Reference Implementation

```java
@Entity
public class Author implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private Long id;
    private String name;
    private String genre;
    private int age;

    @ManyToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinTable(
        name = "author_book",
        joinColumns = @JoinColumn(name = "author_id"),
        inverseJoinColumns = @JoinColumn(name = "book_id")
    )
    private Set<Book> books = new HashSet<>();

    public void addBook(Book book) {
        this.books.add(book);
        book.getAuthors().add(this);
    }

    public void removeBook(Book book) {
        this.books.remove(book);
        book.getAuthors().remove(this);
    }

    public void removeBooks() {
        Iterator<Book> iterator = this.books.iterator();
        while (iterator.hasNext()) {
            Book book = iterator.next();
            book.getAuthors().remove(this);
            iterator.remove();
        }
    }

    @Override
    public boolean equals(Object obj) {
        if (obj == null) return false;
        if (!(obj instanceof Author)) return false;
        return id != null && id.equals(((Author) obj).id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "Author{" + "id=" + id + ", name=" + name + ", genre=" + genre + ", age=" + age + '}';
    }
}

@Entity
public class Book implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private Long id;
    private String title;
    private String isbn;

    @ManyToMany(mappedBy = "books")
    private Set<Author> authors = new HashSet<>();

    @Override
    public boolean equals(Object obj) {
        if (obj == null) return false;
        if (!(obj instanceof Book)) return false;
        return id != null && id.equals(((Book) obj).id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "Book{" + "id=" + id + ", title=" + title + ", isbn=" + isbn + '}';
    }
}
```
