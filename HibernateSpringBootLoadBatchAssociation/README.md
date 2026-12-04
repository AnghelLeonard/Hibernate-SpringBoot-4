# Item 64: How to Fetch Associations in Batches

Before using Hibernate's `@BatchSize` annotation to mitigate the **N+1 query problem**, consider whether `JOIN FETCH` (Item 39), `@NamedEntityGraph` (Item 7), or SQL `JOIN` (Item 43) better fits your use case. When lazy loading in batches is appropriate, `@BatchSize` can be applied at either the **collection level** or the **entity/class level**.

---

## 1. `@BatchSize` at the Collection Level

Annotating a lazy collection with `@BatchSize(size = n)` instructs Hibernate to initialize up to `n` collections in a single `SELECT ... WHERE fk IN (?, ?, ...)` query when one collection is accessed.

```java
@Entity
public class Author implements Serializable {
    ...
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "author", orphanRemoval = true)
    @BatchSize(size = 3)
    private List<Book> books = new ArrayList<>();
    ...
}
```

### Usage Example

```java
@Transactional(readOnly = true)
public void displayAuthorsAndBooks() {
    List<Author> authors = authorRepository.findAll();
    for (Author author : authors) {
        System.out.println("Author: " + author.getName());
        System.out.println("No of books: " + author.getBooks().size() + ", " + author.getBooks());
    }
}
```

### Generated SQL (for 7 Authors with `@BatchSize(size = 3)`)

```sql
-- 1. Fetch all authors
SELECT a1_0.id, a1_0.age, a1_0.genre, a1_0.name FROM author a1_0

-- 2. Initialize books for authors 1, 2, 3
SELECT b1_0.author_id, b1_0.id, b1_0.isbn, b1_0.title FROM book b1_0 WHERE b1_0.author_id IN (?,?,?)

-- 3. Initialize books for authors 4, 5, 6
SELECT b1_0.author_id, b1_0.id, b1_0.isbn, b1_0.title FROM book b1_0 WHERE b1_0.author_id IN (?,?,?)

-- 4. Initialize books for the remaining 7th author
SELECT b1_0.author_id, b1_0.id, b1_0.isbn, b1_0.title FROM book b1_0 WHERE b1_0.author_id=?
```

> **Important:** `@BatchSize(size = 3)` on a collection loads **3 collections** at a time, *not* 3 individual `Book` rows. Hibernate never truncates a collection.

---

## 2. `@BatchSize` at the Class / Entity Level

Annotating the parent entity class with `@BatchSize(size = n)` instructs Hibernate to initialize up to `n` uninitialized entity proxies in one batch when traversing from child to parent (`@ManyToOne`).

```java
@Entity
@BatchSize(size = 3)
public class Author implements Serializable {
    ...
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "author", orphanRemoval = true)
    private List<Book> books = new ArrayList<>();
    ...
}
```

### Usage Example

```java
@Transactional(readOnly = true)
public void displayBooksAndAuthors() {
    List<Book> books = bookRepository.findAll();
    for (Book book : books) {
        System.out.println("Book: " + book.getTitle());
        System.out.println("Author: " + book.getAuthor());
    }
}
```

### Generated SQL (for 7 Books referencing 4 distinct Authors)

```sql
-- 1. Fetch all books
SELECT b1_0.id, b1_0.author_id, b1_0.isbn, b1_0.title FROM book b1_0

-- 2. Batch-fetch the first 3 distinct Author proxies
SELECT a1_0.id, a1_0.age, a1_0.genre, a1_0.name FROM author a1_0 WHERE a1_0.id IN (?,?,?)

-- 3. Fetch the remaining 4th Author proxy
SELECT a1_0.id, a1_0.age, a1_0.genre, a1_0.name FROM author a1_0 WHERE a1_0.id=?
```

> **Note:** `@BatchSize(size = n)` is a maximum upper bound—Hibernate batches up to `n` uninitialized proxies or collections currently present in the Persistence Context.
