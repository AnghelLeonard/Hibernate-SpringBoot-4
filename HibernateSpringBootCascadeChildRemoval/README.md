# Item 6: Why and When to Avoid Removing Child Entities with `CascadeType.REMOVE` and `orphanRemoval=true`

## 1. `CascadeType.REMOVE` vs. `orphanRemoval=true`

* **Deleting a Parent Entity:** Removing an `Author` automatically cascades deletion to its associated `Book` entities if **either** `CascadeType.REMOVE` or `orphanRemoval=true` is enabled. Having both is redundant for parent deletion.
* **Disconnecting a Child Entity:** Calling `removeBook()` or `removeBooks()` (setting `book.setAuthor(null)` and removing from the collection) behaves differently depending on `orphanRemoval`:
  * `orphanRemoval = true`: Triggers a `DELETE` statement to remove the unreferenced child row.
  * `orphanRemoval = false`: Triggers an `UPDATE` statement setting `author_id = NULL` (regardless of `CascadeType.REMOVE`).

---

## 2. Why They Fail at Scale

When deleting a parent entity via `delete()`, `deleteById()`, `deleteAll()`, or `deleteAllById()`:
1. Hibernate loads all associated child entities into the Persistence Context via a `SELECT` query (if not already loaded).
2. Hibernate executes **one separate `DELETE` statement per child** plus one `DELETE` statement for the parent.

```sql
DELETE FROM book WHERE id = ?
DELETE FROM book WHERE id = ?
DELETE FROM book WHERE id = ?
DELETE FROM author WHERE id = ?
```

> Both `CascadeType.REMOVE` and `orphanRemoval=true` produce the exact same `N + 1` `DELETE` statements.

---

## 3. When to Use vs. When to Avoid

| Strategy | Best Use Case | Key Trade-offs |
| :--- | :--- | :--- |
| **`CascadeType.REMOVE` / `orphanRemoval=true`** | Sporadic deletions of a small number of managed entities. | Preserves entity state transitions and enforces **automatic Optimistic Locking (`@Version`)**, but triggers one `DELETE` per child. |
| **Bulk Operations (`@Query` / `deleteAllInBatch`)** | Deleting parents with large child collections or deleting multiple parents at once. | Executes in **2 `DELETE` statements total**, but bypasses `@Version` optimistic locking, ignores cascades/orphan removal, and requires manual Persistence Context management. |

---

## 4. Efficient Bulk Deletion Patterns

### A. Single Parent Loaded (Children Unloaded)

```java
// BookRepository
@Transactional
@Modifying(flushAutomatically = true, clearAutomatically = true)
@Query("DELETE FROM Book b WHERE b.author.id = ?1")
int deleteByAuthorIdentifier(Long id);

// AuthorRepository
@Transactional
@Modifying(flushAutomatically = true, clearAutomatically = true)
@Query("DELETE FROM Author a WHERE a.id = ?1")
int deleteByIdentifier(Long id);

// Service
@Transactional
public void deleteViaIdentifiers(Long authorId) {
    bookRepository.deleteByAuthorIdentifier(authorId);
    authorRepository.deleteByIdentifier(authorId);
}
```

### B. Multiple Parents Loaded (Children Unloaded)

```java
// BookRepository
@Transactional
@Modifying(flushAutomatically = true, clearAutomatically = true)
@Query("DELETE FROM Book b WHERE b.author IN ?1")
int deleteBulkByAuthors(List<Author> authors);

// Service
@Transactional
public void deleteViaBulkIn(int age) {
    List<Author> authors = authorRepository.findByAge(age);
    bookRepository.deleteBulkByAuthors(authors);
    authorRepository.deleteAllInBatch(authors);
}
```

### C. Parents and Children Already Loaded

```java
@Transactional
public void deleteViaDeleteAllInBatch(String genre) {
    List<Author> authors = authorRepository.findByGenreWithBooks(genre);
    List<Book> books = new ArrayList<>();
    for (Author author : authors) {
        books.addAll(author.getBooks());
    }

    bookRepository.deleteAllInBatch(books);
    authorRepository.deleteAllInBatch(authors);
}
```

> **Note:** Built-in `deleteAllInBatch()` and `deleteAllByIdInBatch()` methods do **not** automatically flush or clear the Persistence Context.
