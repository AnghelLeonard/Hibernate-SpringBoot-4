# Item 1: How to Effectively Shape the `@OneToMany` Association

A bidirectional `@OneToMany` association is preferred over a unidirectional one, provided the "many" side does not grow into an unmanageable number of records (e.g., millions of children).

## Best Practices

* **Cascade from Parent to Child:** Always place `CascadeType.ALL` on the parent (`@OneToMany`) side rather than the child (`@ManyToOne`) side.
* **Set `mappedBy` on the Parent:** Mark the parent side as the inverse side using `mappedBy` so Hibernate mirrors the child's `@ManyToOne` foreign key mapping instead of creating an extra join table.
* **Enable `orphanRemoval`:** Add `orphanRemoval = true` on the parent side to automatically delete child rows that are no longer referenced by a parent.
* **Synchronize Both Sides:** Use helper methods on the parent entity (`addChild()`, `removeChild()`, `removeChildren()`) to keep both sides of the association aligned in memory.
* **Override `equals()` and `hashCode()` on the Child:** For auto-generated database IDs, check `id != null && id.equals(...)` in `equals()` and return `getClass().hashCode()` in `hashCode()` to maintain consistency across entity states.
* **Use `FetchType.LAZY` Everywhere:** Explicitly set `@ManyToOne(fetch = FetchType.LAZY)` since it defaults to `EAGER`, whereas `@OneToMany` is already `LAZY` by default.
* **Keep `toString()` Safe:** Include only basic attributes in `toString()` to avoid `LazyInitializationException`, extra SQL queries, or infinite recursion (`StackOverflowError`).
* **Specify `@JoinColumn`:** Explicitly name the foreign key column on the owning `@ManyToOne` side (e.g., `@JoinColumn(name = "author_id")`).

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

    @OneToMany(cascade = CascadeType.ALL, mappedBy = "author", orphanRemoval = true)
    private List<Book> books = new ArrayList<>();

    public void addBook(Book book) {
        this.books.add(book);
        book.setAuthor(this);
    }

    public void removeBook(Book book) {
        book.setAuthor(null);
        this.books.remove(book);
    }

    public void removeBooks() {
        Iterator<Book> iterator = this.books.iterator();
        while (iterator.hasNext()) {
            Book book = iterator.next();
            book.setAuthor(null);
            iterator.remove();
        }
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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id", referencedColumnName = "id")
    private Author author;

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
