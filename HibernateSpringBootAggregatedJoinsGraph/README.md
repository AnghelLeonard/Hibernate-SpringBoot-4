# Item 43: How to handle a huge Cartesian Product  via aggregated joins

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