# Item 35: How to Effectively Fetch Parent and Association in One `SELECT`

## Overview
Always declare associations as `FetchType.LAZY` at the entity level. When you need to load and **modify** both a parent entity and its lazy association in a single database round trip, override the fetch plan at the query level using **`JOIN FETCH`**.

## Why Not `FetchType.EAGER` or `JOIN + DTO`?
* **`FetchType.EAGER`:** Cannot be overridden to `LAZY` per query, causing unnecessary joins across all queries.
* **`JOIN + DTO`:** Read-only; cannot be used if the application plans to modify entities and leverage Dirty Checking.

## Example
```java
@Repository
@Transactional(readOnly = true)
public interface AuthorRepository extends JpaRepository<Author, Long> {
    @Query("SELECT a FROM Author a JOIN FETCH a.books WHERE a.name = ?1")
    Author fetchAuthorWithBooksByName(String name);
}

@Repository
@Transactional(readOnly = true)
public interface BookRepository extends JpaRepository<Book, Long> {
    @Query("SELECT b FROM Book b JOIN FETCH b.author WHERE b.isbn = ?1")
    Book fetchBookWithAuthorByIsbn(String isbn);
}
```
* **Deduplication:** While SQL joins duplicate parent columns for every child row, Hibernate automatically deduplicates the parent entity instances in memory.
