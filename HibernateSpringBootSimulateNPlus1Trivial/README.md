# Item 116: Why and How to Prevent N+1 Issues

* **Core Idea:** Fetching a list of parent entities and then accessing their relationships in a loop triggers 1 query for the list plus N extra queries for the children. Even `FetchType.EAGER` causes N+1 in JPQL or `findAll()`.
* **How to fix it:** Set all associations to `FetchType.LAZY` and fetch the full object graph in one round-trip using `LEFT JOIN FETCH`.
* **Pagination rule:** Never use `JOIN FETCH` on a `@OneToMany` collection with `Pageable`. Instead, join-fetch `*-to-One` paths and use `@BatchSize` on collections, or use two-step ID pagination.

```java
@Query("""
    SELECT b FROM Book b
    LEFT JOIN FETCH b.publisher
    LEFT JOIN FETCH b.royaltyContract
    LEFT JOIN FETCH b.bookAuthors ba
    LEFT JOIN FETCH ba.author a
    LEFT JOIN FETCH a.agency
    WHERE b.status = :status
    """)
List<Book> findPublishedWithFullGraph(@Param("status") String status);
```
