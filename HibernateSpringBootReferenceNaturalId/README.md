# Item 83: Reference a `@NaturalId` Column in an Association

Normally, a foreign key points to the parent table's primary key (`id`). However, JPA lets you link a relationship to any unique column—such as a `@NaturalId` like `email`.

## 1. Define the Parent Entity with a `@NaturalId`

Mark the unique column as a natural ID on the `Author` entity:

```java
@Entity
public class Author implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "author_sequence")
    @SequenceGenerator(name = "author_sequence", allocationSize = 50)
    private Long id;

    private Integer age;
    private String name;
    private String genre;

    @NaturalId(mutable = false)
    @Column(nullable = false, updatable = false, unique = true, length = 50)
    private String email;
}
```

## 2. Point `@JoinColumn` to the Unique Column

On the `Book` entity, use `referencedColumnName = "email"` inside `@JoinColumn`. This creates an `author_email` foreign key column in the `book` table instead of `author_id`.

```java
@Entity
public class Book implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "book_sequence")
    @SequenceGenerator(name = "book_sequence", allocationSize = 50)
    private Long id;

    private String title;
    private String isbn;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(referencedColumnName = "email")
    private Author author;
}
```

## 3. Querying the Association

When you access `book.getAuthor()`, Hibernate queries the `author` table using `email` instead of `id`:

```java
@Transactional(readOnly = true)
public void fetchBookWithAuthor() {
    Book book = bookRepository.findByTitle("Anthology gaps");
    Author author = book.getAuthor(); // Triggers: SELECT ... FROM author WHERE email = ?
}
```
