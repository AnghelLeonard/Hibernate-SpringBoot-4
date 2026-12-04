# Item 69: How to Merge Entity Collections

## Overview
When a collection of child entities (e.g., `List<Book>`) is modified while **detached** from its parent entity (`Author`), naively calling `author.setBooks(detachedBooks)` on a managed parent fails, while detaching and merging the entire parent triggers an extra `SELECT` query.

By fetching the parent and its children via `JOIN FETCH` and performing a **three-step manual merge**, you can synchronize additions, updates, and removals in the minimum number of SQL statements.

---

## Scenario Setup
Assume `Author` and `Book` have a bidirectional lazy `@OneToMany` relationship (`CascadeType.ALL`, `orphanRemoval = true`).

1. A detached `List<Book>` (`detachedBooks`) is fetched and modified outside a transaction:
   * **Updated:** Book `id=1` title changed to `"A History of Ancient Rome"`.
   * **Removed:** Book `id=2` removed from the list.
   * **Added:** New Book `id=5` (`"History In 100 Minutes"`) added to the list.

---

## Step 1: Fetch Managed Parent & Children with `JOIN FETCH`
Load the `Author` and its current `books` collection into the Persistence Context in a single query:

```java
@Repository
@Transactional(readOnly = true)
public interface AuthorRepository extends JpaRepository<Author, Long> {

    @Query(value = "SELECT a FROM Author a JOIN FETCH a.books WHERE a.name = ?1")
    Author authorAndBooks(String name);
}
```

---

## Step 2: Three-Step Manual Merge
Inside a `@Transactional` service method, synchronize the managed `author.getBooks()` collection against `detachedBooks`:

```java
@Transactional
public void updateBooksOfAuthor(String name, List<Book> detachedBooks) {
    Author author = authorRepository.authorAndBooks(name);

    // 1. Remove books that exist in DB/Persistence Context but are absent from detachedBooks
    List<Book> booksToRemove = author.getBooks().stream()
        .filter(b -> !detachedBooks.contains(b))
        .collect(Collectors.toList());
    booksToRemove.forEach(author::removeBook);

    // 2. Identify new books and update existing books found in detachedBooks
    List<Book> newBooks = detachedBooks.stream()
        .filter(b -> !author.getBooks().contains(b))
        .collect(Collectors.toList());

    detachedBooks.stream()
        .filter(b -> !newBooks.contains(b))
        .forEach(b -> {
            b.setAuthor(author);
            Book mergedBook = bookRepository.save(b);
            author.getBooks().set(
                author.getBooks().indexOf(mergedBook), mergedBook
            );
        });

    // 3. Add brand-new books to the managed parent
    newBooks.forEach(author::addBook);
}
```

*(Note: Ensure `Book` implements `equals()` and `hashCode()` properly based on entity identity so `contains()` and `indexOf()` match existing records accurately.)*

---

## Generated SQL Statements
Aside from the initial `JOIN FETCH` query, Hibernate executes only the exact DML statements required:

```sql
-- 1. Insert new book
INSERT INTO book (author_id, isbn, title, id) VALUES (?, ?, ?, ?)
-- Binding: [2, 005-JN, History In 100 Minutes, 5]

-- 2. Update modified book
UPDATE book SET author_id = ?, isbn = ?, title = ? WHERE id = ?
-- Binding: [2, 001-JN, A History of Ancient Rome, 1]

-- 3. Delete removed book (via orphanRemoval = true)
DELETE FROM book WHERE id = ?
-- Binding: [2]
```

---

## Key Takeaways
* Never assign a detached collection directly onto a managed entity (`author.setBooks(detachedBooks)`).
* Use manual collection reconciliation (remove missing $ightarrow$ merge existing $ightarrow$ add new) when synchronizing standalone child collections onto a managed parent without incurring extra `SELECT` round trips.
* If both the parent and its child collection were fetched and modified together while detached, standard `CascadeType.ALL` + `merge()` on the parent handles synchronization automatically.
