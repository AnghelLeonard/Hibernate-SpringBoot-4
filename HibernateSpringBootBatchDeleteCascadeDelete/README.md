# Item 63: How to Efficiently Batch Deletes (With Associations)

Consider a bidirectional lazy `@OneToMany` association between `Author` and `Book` where deleting an `Author` must also delete their associated `Book` records.

---

## Approach 1: `orphanRemoval = true`

`orphanRemoval = true` instructs Hibernate to delete child entities when they are disassociated from their parent (unlike `CascadeType.REMOVE`, which only triggers when the parent itself is removed).

```java
@OneToMany(cascade = CascadeType.ALL, mappedBy = "author", orphanRemoval = true)
private List<Book> books = new ArrayList<>();
```

### Option A: `deleteAllInBatch()` (Bulk Delete)
Calling `authorRepository.deleteAllInBatch()` directly will fail with a `SQLIntegrityConstraintViolationException` due to the foreign key on `book.author_id`. You must delete the child table first:

```java
@Transactional
public void deleteAuthorsAndBooksViaDeleteAllInBatch() {
    bookRepository.deleteAllInBatch();
    authorRepository.deleteAllInBatch();
}
```
*(Fastest for wiping entire tables, though it bypasses JDBC batching, `@Version`, and Persistence Context synchronization.)*

### Option B: `deleteAll()` / `delete()` (Unoptimized Batching)
Calling `authorRepository.deleteAll(authors)` or `authors.forEach(authorRepository::delete)` triggers batched `DELETE` statements with optimistic locking (`WHERE id = ? AND version = ?`). However, because Hibernate interleaves child and parent deletes per author (`book` batch -> `author` batch -> `book` batch -> `author` batch), deleting 10 authors with 5 books each creates **20 separate JDBC batches**.

### Option C: Dissociate Children First (Optimized Batching)
By dissociating the books first and flushing, Hibernate batches all `book` deletes together before batching all `author` deletes—reducing 20 batches down to **3 batches** (for 10 authors, 50 books, batch size 30):

Helper method in `Author`:

```java
public void removeBooks() {
    Iterator<Book> iterator = this.books.iterator();
    while (iterator.hasNext()) {
        Book book = iterator.next();
        book.setAuthor(null);
        iterator.remove();
    }
}
```

Service method:

```java
@Transactional
public void deleteAuthorsAndBooksViaDelete() {
    List<Author> authors = authorRepository.fetchAuthorsAndBooks(60);
    authors.forEach(Author::removeBooks);
    authorRepository.flush();
    // or authorRepository.deleteAll(authors);
    authors.forEach(authorRepository::delete);
}
```

---

## Approach 2: Database-Level `ON DELETE CASCADE`

You can delegate cascading deletes directly to the database using Hibernate's `@OnDelete` annotation (or a Flyway/Liquibase DDL migration):

```java
@OneToMany(cascade = CascadeType.ALL, mappedBy = "author", orphanRemoval = false)
@OnDelete(action = OnDeleteAction.CASCADE) // Not needed if managed via Flyway
private List<Book> books = new ArrayList<>();
```

Generated DDL constraint:

```sql
ALTER TABLE IF EXISTS book
ADD CONSTRAINT FKklnrv3weler2ftkweewlky958 FOREIGN KEY (author_id)
REFERENCES author ON DELETE CASCADE
```

> **Caveat:** Because `ON DELETE CASCADE` executes at the database level without JPA state transitions or entity removal events, the Persistence Context is not automatically synchronized for deleted child entities. (In MySQL, ensure the InnoDB storage engine is used.)
