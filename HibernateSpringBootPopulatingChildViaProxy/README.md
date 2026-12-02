# Item 12: How to Populate a Child-Side Parent Association via a Hibernate-Specific Proxy

## Overview
* When persisting a child entity (`Book`) that references an existing parent (`Author`) via `@ManyToOne` or `@OneToOne`, fetching the full parent entity with `findById()` triggers an unnecessary `SELECT` query.
* Calling `getReferenceById()` (which delegates to `EntityManager#getReference()`) returns an uninitialized Hibernate proxy containing only the primary key, allowing Hibernate to populate the foreign key without hitting the database.

## Comparison
* **`findById(1L)`:** Executes `SELECT ... FROM author WHERE id = 1` followed by `INSERT INTO book ...`.
* **`getReferenceById(1L)`:** Executes **only** `INSERT INTO book ...`.

## Example
```java
@Transactional
public void addBookToAuthor() {
    // Returns an uninitialized proxy; no SELECT query is executed
    Author proxy = authorRepository.getReferenceById(1L);

    Book book = new Book();
    book.setIsbn("001-MJ");
    book.setTitle("The Canterbury Anthology");
    book.setAuthor(proxy);

    bookRepository.save(book);
}
```

## Additional Notes
* Avoid assigning manual IDs with `save()` (which triggers `merge()` and a lead `SELECT`); prefer generated IDs or `persist()`.
* Hibernate 6.0 / Jakarta Persistence 3.2 also adds `EntityManager#getReference(T entity)` for detached instances.
