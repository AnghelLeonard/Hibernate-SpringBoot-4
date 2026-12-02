# Item 43: How to Handle a Huge Cartesian Product via Aggregated Joins & Avoid `@Fetch(FetchMode.JOIN)`

## Part 1: Splitting Multi-Collection Fetches to Eliminate Cartesian Products
Joining 5+ tables with multiple one-to-many and many-to-many collections in a single SQL query creates a massive Cartesian product and risks `MultipleBagFetchException`.

**Solution:** Execute multiple focused `JOIN FETCH` queries within the **same read-only `@Transactional` Persistence Context**. Hibernate automatically stitches the object graph together in memory via managed entity references:
```java
@Transactional(readOnly = true)
public List<Author> fetchFullGraph() {
    List<Author> authors = authorRepository.findAuthorsAndBooks();
    authors = authorRepository.findAuthorsAndTags();
    bookRepository.findBooksAndPublishersAndReviews();
    reviewRepository.findReviewsAndReviewers();
    return authors; // Fully populated hierarchy in 4 fast queries
}
```

## Part 2: Why to Avoid `@Fetch(FetchMode.JOIN)`
* Hibernate's `@Fetch(FetchMode.JOIN)` only works for direct ID lookups (`findById()`).
* For JPQL or derived queries like `findAll()`, Hibernate **ignores** `FetchMode.JOIN` and falls back to `FetchMode.SELECT`, causing **N+1** queries.
* **Best Practice:** Keep associations `FetchType.LAZY` and use `JOIN FETCH` or `@EntityGraph` on repository query methods instead.
