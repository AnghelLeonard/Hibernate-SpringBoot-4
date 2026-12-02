# Item 29: Why Pay Attention to Spring Projections that Include Associated Collections

## Overview
Using nested Spring interface projections with collections (e.g., `List<BookSummary> getBooks()`) is a major performance trap.

## Why Nested Collection Projections Fail Performance
* **With Query Builder (`findBy()`):** Triggers **N+1** queries and loads full entities into the Persistence Context.
* **With Explicit `JOIN`:** Loads full entities into the Persistence Context and breaks the parent-child hierarchy (creating one parent wrapper per child row).
* **With `JOIN FETCH`:** Preserves hierarchy in 1 query, but still loads full entities into the Persistence Context.

## Optimal Solutions (Bypassing Persistence Context)
Fetch flat rows selecting only needed columns, then group them in memory:
1. **Java Records + `Collectors.groupingBy()`:**
   ```java
   public record FlatRecordAuthorBook(String name, String genre, String title) {}

   @Query("SELECT new com.bookstore.dto.FlatRecordAuthorBook(a.name, a.genre, b.title) FROM Author a JOIN a.books b")
   List<FlatRecordAuthorBook> findFlat();
   ```
2. **`List<Object[]>` + Custom Transformer:** Group rows by `authorId` in a `LinkedHashMap` to reconstruct the parent-child DTO tree.
3. **`JdbcTemplate` with `ResultSetExtractor`:** Directly maps the JDBC `ResultSet` into nested DTOs with zero JPA overhead.
