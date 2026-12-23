# Item 112: How to Apply Keyset Pagination to JOINs

## Overview
When applying single-query keyset pagination directly over a flattened `JOIN` (`Author` -> `Book`) without `JOIN FETCH`, a parent entity's children can span across a page boundary. Using only `lastAuthorId` as the cursor will drop the remaining child rows of that parent on the next page.

## Solution: Composite `(parentId, childId)` Cursor
* Include both the parent identifier and the child identifier in the `ORDER BY` clause and the tuple `WHERE` comparison so traversal resumes at the exact child record where the previous page stopped.

```java
@Query("""
        SELECT new com.bookstore.dto.AuthorBookFlatDto(
            a.id, a.name, a.age, b.id, b.title, b.isbn
        )
        FROM Author a
        JOIN a.books b
        WHERE a.genre = :genre
          AND (a.id, b.id) > (:lastAuthorId, :lastBookId)
        ORDER BY a.id ASC, b.id ASC
        """)
List<AuthorBookFlatDto> fetchNextPageOfDto(
        @Param("genre") String genre,
        @Param("lastAuthorId") Long lastAuthorId,
        @Param("lastBookId") Long lastBookId,
        Limit limit);
```
