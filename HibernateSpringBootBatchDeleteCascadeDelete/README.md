# Item 62: How to Efficiently Batch Deletes (No Associations)

To enable delete batching for standalone entities (such as `Author` without associations), configure the batch size and versioned data settings:

```properties
spring.jpa.properties.hibernate.jdbc.batch_size=30
spring.jpa.properties.hibernate.jdbc.batch_versioned_data=true
```

---

## 1. Built-In `deleteAllInBatch()` (Bulk Operation — No JDBC Batching)

`deleteAllInBatch()` executes a single bulk SQL `DELETE` statement rather than JDBC batching:

```java
public void deleteAuthorsViaDeleteAllInBatch() {
    authorRepository.deleteAllInBatch();
}
```

Generated SQL:

```sql
DELETE FROM author a1_0
```

### Characteristics
- **Performance:** Very fast for deleting all rows (single database round trip).
- **No JDBC Batching:** `Batch: False` in JDBC logs.
- **No Optimistic Locking:** Ignores `@Version`.
- **Persistence Context & Callbacks:** Does not synchronize the Persistence Context or trigger `@PreRemove` / `@PostRemove` callbacks. Flush before and clear/close after if entities are already loaded in memory.
- **Variants:** `deleteAllInBatch(Iterable<T>)` and `deleteAllByIdInBatch(Iterable<ID>)` also avoid JDBC batching, generating a single `DELETE ... WHERE id IN (...)` statement.

---

## 2. Built-In `deleteAll()` Methods (Uses JDBC Batching)

Calling `deleteAll(Iterable<? extends T> entities)` relies on `EntityManager.remove()` under the hood, which enables JDBC batching and keeps the Persistence Context synchronized:

```java
@Transactional
public void deleteAuthorsViaDeleteAll() {
    List<Author> authors = authorRepository.findByAgeLessThan(60);
    authorRepository.deleteAll(authors);
}
```

Generated SQL (executed in JDBC batches of size 30):

```sql
DELETE FROM author WHERE id = ? AND version = ?
```

### Characteristics
- **JDBC Batching Active:** Groups `DELETE` statements according to `hibernate.jdbc.batch_size`.
- **Optimistic Locking Active:** Includes `version = ?` in the `WHERE` clause to prevent lost updates.
- **Persistence Context Synced:** Transitions each entity state from `managed` to `removed`.
- **Variants:** `deleteAllById(Iterable<? extends ID>)` and parameterless `deleteAll()` (which calls `findAll()` first) also use JDBC batching.

---

## 3. Built-In `delete(T entity)` Method (Uses JDBC Batching)

Iterating over a collection and calling `delete(T entity)` produces the exact same batched behavior as `deleteAll(Iterable)`:

```java
@Transactional
public void deleteAuthorsViaDelete() {
    List<Author> authors = authorRepository.findByAgeLessThan(60);
    authors.forEach(authorRepository::delete);
}
```

> **Note:** `deleteById(ID id)` invokes `findById()` followed by `delete()`.

---

## Summary Comparison

| Method | Uses JDBC Batching? | Honors `@Version`? | Syncs Persistence Context? | Best Use Case |
| :--- | :---: | :---: | :---: | :--- |
| `deleteAllInBatch()` | No (Single SQL) | No | No | Deleting all records in a table quickly |
| `deleteAllInBatch(Iterable)` | No (`IN` clause) | No | No | Fast bulk deletion by IDs without locking checks |
| `deleteAll(Iterable)` / `delete()` | **Yes** | **Yes** | **Yes** | Deleting subsets of entities with optimistic locking |
