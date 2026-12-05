# Item 87: Use a Dedicated Entity for a Many-to-Many Junction Table

A standard `@ManyToMany` annotation hides the junction table (`author_book`), which works fine if it only stores two foreign keys. However, if you need extra columns on that link—such as `publishedOn`—you must turn the junction table into its own entity.

## 1. Create the Composite Key

```java
@Embeddable
public class AuthorBookId implements Serializable {

    @Column(name = "author_id")
    private Long authorId;

    @Column(name = "book_id")
    private Long bookId;

    public AuthorBookId() {}
    public AuthorBookId(Long authorId, Long bookId) {
        this.authorId = authorId;
        this.bookId = bookId;
    }
    // getters, setters, equals(), hashCode()
}
```

## 2. Map the Junction Entity with `@MapsId`

Link both parent entities (`Author` and `Book`) using `@ManyToOne` and `@MapsId`, then add your extra columns:

```java
@Entity
public class AuthorBook implements Serializable {

    @EmbeddedId
    private AuthorBookId id;

    @MapsId("authorId")
    @ManyToOne(fetch = FetchType.LAZY)
    private Author author;

    @MapsId("bookId")
    @ManyToOne(fetch = FetchType.LAZY)
    private Book book;

    private Instant publishedOn = Instant.now();

    public AuthorBook() {}
    public AuthorBook(Author author, Book book) {
        this.author = author;
        this.book = book;
        this.id = new AuthorBookId(author.getId(), book.getId());
    }
}
```

## 3. Replace `@ManyToMany` with Two `@OneToMany` Sides

```java
@Entity
public class Author implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToMany(mappedBy = "author", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AuthorBook> books = new ArrayList<>();
}

@Entity
public class Book implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToMany(mappedBy = "book", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AuthorBook> authors = new ArrayList<>();
}
```

## Simpler Alternative: Surrogate Key + Unique Constraint

If you want to skip writing an `@Embeddable` class, give `AuthorBook` its own auto-generated `@Id` and enforce uniqueness on `(author_id, book_id)`:

```java
@Entity
@Table(
    name = "author_book",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_author_book",
        columnNames = {"author_id", "book_id"}
    )
)
public class AuthorBook implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    // @ManyToOne author, @ManyToOne book, and extra fields
}
```
