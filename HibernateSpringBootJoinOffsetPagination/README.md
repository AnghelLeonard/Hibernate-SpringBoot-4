# Item 111: How to Paginate JOINs

## Overview
Applying `Pageable` directly to a one-to-many `JOIN` (such as `Author` -> `Book`) paginates the flattened child rows rather than the parent entities—which can split a single parent's children across multiple pages (result-set truncation).

## Five Strategies to Paginate Parent-Child DTOs Without Splitting Parents

1. **`DENSE_RANK()` Window Function (Single Query):**
   Assigns a sequential rank (`pos`) per distinct parent (`DENSE_RANK() OVER (ORDER BY a.name ASC, a.id ASC)`) and filters `pos` in an outer query. Simple, though it joins all parent-child rows before ranking.
2. **`EXISTS` Subquery with `IN` (Single Query, Faster at Scale):**
   Paginates parent IDs first inside a subquery using `EXISTS (SELECT 1 FROM Book b2 WHERE b2.author = a2)` with `LIMIT`/`OFFSET`, then joins `Book` only for those selected parent IDs.
3. **Two-Query `EXISTS` Approach (Two Round-Trips):**
   Splits the subquery into two portable calls: fetch `List<Long>` parent IDs first, then fetch joined DTOs via `WHERE a.id IN :ids`.
4. **Keyset (Cursor) Pagination with `EXISTS` (Fastest at Scale):**
   Replaces `OFFSET` inside the `EXISTS` parent subquery with a composite tuple filter `(a2.createdAt, a2.id) > (:lastCreatedAt, :lastId)` backed by a `(genre, created_at, id)` index.
5. **Single Round-Trip with Total Parent Count (CTEs):**
   Combines `ROW_NUMBER() OVER (...)` and `COUNT(*) OVER ()` inside a `WITH` CTE over distinct qualifying parents before joining child `Book` rows.

## Recommended Keyset + `EXISTS` Pattern
```java
@Query("""
        SELECT a.id, a.name, a.age, a.createdAt, b.title, b.isbn
        FROM Author a
        JOIN a.books b
        WHERE a.id IN (
            SELECT a2.id
            FROM Author a2
            WHERE a2.genre = :genre
              AND (a2.createdAt, a2.id) > (:lastCreatedAt, :lastId)
              AND EXISTS (SELECT 1 FROM Book b2 WHERE b2.author = a2)
            ORDER BY a2.createdAt ASC, a2.id ASC
            LIMIT :size
        )
        ORDER BY a.createdAt ASC, a.id ASC, b.title ASC
        """)
List<AuthorBookFlatDtoKeyset> fetchNextListOfDtoKeyset(
        @Param("genre") String genre,
        @Param("lastCreatedAt") Instant lastCreatedAt,
        @Param("lastId") Long lastId,
        @Param("size") int size);
```
