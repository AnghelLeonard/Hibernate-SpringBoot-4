# Item 114: How to Fix `HHH90003004`

## Overview
`HHH90003004` warns that Hibernate is paginating a collection fetch join in JVM memory rather than on the database—risking `OutOfMemoryError` on large tables.

## 1. Fail Fast in Production
Enable Hibernate's fail-on-memory-pagination flag so risky queries throw an immediate exception instead of silently exhausting heap memory:
```properties
spring.jpa.properties.hibernate.query.fail_on_pagination_over_collection_fetch=true
```

## 2. Portable Two-Query Pagination Pattern
1. **Query 1:** Fetch a paginated slice of parent IDs (`Page<Long>` or `List<Tuple>` with `COUNT(*) OVER()`).
2. **Query 2:** Fetch the full entity graphs for those IDs via `JOIN FETCH` or `@EntityGraph` using `WHERE a.id IN :ids`.

```java
@Transactional(readOnly = true)
public Page<Author> fetchPageOfAuthorsWithBooksByGenre(int page, int size) {
    Pageable pageable = PageRequest.of(
            page, size, Sort.by(Sort.Direction.ASC, "name", "id"));
    Page<Long> pageOfIds = authorRepository.fetchPageOfIdsByGenre("Anthology", pageable);

    if (pageOfIds.isEmpty()) {
        return Page.empty(pageable);
    }

    List<Author> authors = authorRepository.fetchWithBooksJoinFetch(pageOfIds.getContent());
    return new PageImpl<>(authors, pageable, pageOfIds.getTotalElements());
}
```

## Key Safeguards
* **Guard Empty Lists & Bound `IN (?)` Size:** Always check `isEmpty()` before running `WHERE a.id IN :ids`, and cap `spring.data.web.pageable.max-page-size` so the `IN` list never exceeds database bind-parameter limits (e.g., Oracle's 1,000-element limit).
* **Do Not Mix `JOIN FETCH` with `COUNT(*) OVER()`:** Row multiplication from collection joins distorts window counts; keep `COUNT(*) OVER()` on the parent-ID query instead.
