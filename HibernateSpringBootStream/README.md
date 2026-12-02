# Item 44: How to Stream the Result Set

## Overview
Spring Data JPA supports returning `java.util.stream.Stream<T>` to process large datasets incrementally without loading all rows into JVM memory at once. Always consume streams inside a `try-with-resources` block within `@Transactional(readOnly = true)`.

## Database-Specific Configuration
* **PostgreSQL:** Set `@Transactional(readOnly = true)` and configure a fetch size hint (`AvailableHints.HINT_FETCH_SIZE`, e.g., `"100"`) so the JDBC driver uses a server-side cursor to fetch chunks.
* **MySQL:** Either set fetch size to `Integer.MIN_VALUE` (streams rows one-by-one over the network without server cursors) or add `useCursorFetch=true` to the JDBC URL alongside `HINT_FETCH_SIZE`.

```java
@Query("SELECT a FROM Author a")
@QueryHints(@QueryHint(name = AvailableHints.HINT_FETCH_SIZE, value = "100"))
Stream<Author> streamAll();
```

## When to Stream vs. Paginate vs. Bulk SQL
* **Web UI / REST APIs:** Use **SQL pagination** (users only view 10–50 rows at a time).
* **Aggregations / Batch Updates:** Use **bulk SQL or stored procedures** inside the database to avoid network transfer.
* **Large File Exports (CSV/JSON):** Use **`Stream<T>`**, keeping in mind that long-running streams hold a database connection open for the entire duration.
