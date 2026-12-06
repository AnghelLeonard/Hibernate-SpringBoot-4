# Item 91: Map `@ManyToOne` Relationship to an SQL Query via `@JoinFormula`

## Goal
Link two entities using a custom SQL subquery instead of a standard foreign key column.

---

## Scenario
When fetching a `Book`, you also want to easily get the **next cheaper book** by the same author—or get an `Author`'s **cheapest book**—without writing extra repository queries.

---

## 1. Mapping on `Book` (Next Cheaper Book)
Combine `@ManyToOne(fetch = FetchType.LAZY)` with Hibernate's `@JoinFormula`. Write a subquery in parentheses that returns the ID of the target row.

* **Important:** Unqualified column names (like `price` and `author_id`) refer to the outer `book` table.

```java
@Entity
public class Book implements Serializable {
    @Id
    private Long id;
    private String title;
    private Integer price;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id")
    private Author author;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinFormula("""
        (
          SELECT b.id FROM book b 
          WHERE b.price < price AND b.author_id = author_id 
          ORDER BY b.price DESC LIMIT 1
        )
        """)
    private Book nextBook;
}
```

**Usage:**
```java
Book book = bookRepository.findById(7L).orElseThrow();
Book nextBook = book.getNextBook(); // Returns null if no cheaper book exists
```

---

## 2. Mapping on `Author` (Cheapest Book)
You can also use `@JoinFormula` on `Author` to find their cheapest book:

```java
@Entity
public class Author implements Serializable {
    @Id
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinFormula("""
        (
          SELECT b.id FROM book b 
          WHERE b.author_id = id 
          ORDER BY b.price ASC LIMIT 1
        )
        """)
    private Book cheapestBook;
}
```

**Usage:**
```java
Author author = authorRepository.findById(1L).orElseThrow();
Book cheapestBook = author.getCheapestBook();
```

---

## Performance Note
* Always use `FetchType.LAZY` so the subquery only runs when needed.
* Be careful when loading large lists of entities, because the subquery runs for every single row fetched.
