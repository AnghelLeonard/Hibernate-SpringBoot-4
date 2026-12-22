# Item 103: How to Optimize Offset Pagination with `COUNT(*) OVER()`

## Overview
Standard `Page<T>` queries execute two separate database round-trips per page: one `SELECT` for the data slice and a second `SELECT COUNT(*)` for total elements. You can either eliminate the count entirely with `Slice<T>` or merge both operations into a single round-trip using the `COUNT(*) OVER()` window function.

## Key Strategies

### 1. Avoid `COUNT(*)` When Total Pages Are Unneeded
* **Low-Churn Datasets & Caching:** For historical logs or static catalogs, cache the total count with a short TTL or query it only once on initial load.
* **Use `Slice<T>`:** Fetches `size + 1` records to determine `hasNext` without running `COUNT(*)`, ideal for mobile feeds and "Load More" UIs.

### 2. Single Round-Trip with `COUNT(*) OVER()` (DTO Projections)
* Combine data retrieval and total row counting in one query using a Spring interface projection or DTO, annotating `getTotal()` with `@JsonIgnore` so it is excluded from the JSON payload.
* Prefer DTO projections over fetching managed/read-only entities solely to map them into DTOs.

```java
public interface AuthorDto {
    String getName();
    int getAge();

    @JsonIgnore
    long getTotal();
}

@Query("SELECT a.name AS name, a.age AS age, COUNT(*) OVER() AS total FROM Author a")
List<AuthorDto> fetchAllJpql(Pageable pageable);
```

### 3. Single Round-Trip for Entities (`@Formula`)
* Because `@Transient` fields are not populated by JPQL/HQL queries, use Hibernate's `@Formula("COUNT(*) OVER()")` on entities that must be loaded for state modification.

### 4. Native Query & Dialect Caveats
* **Fragile Native Rewriting:** Spring Data JPA rewrites native queries using regex (`DefaultQueryEnhancer`) by default—or strict AST parsing if `JSqlParser` is on the classpath. Complex native SQL (CTEs, `UNION`, complex aliases) should provide an explicit `countQuery`.
* **Dialect Syntax Differences:** MySQL supports `LIMIT offset, count` (reversed parameter order) and `LIMIT count OFFSET offset`; PostgreSQL, SQL Server (2012+), and Oracle (12c+) support the SQL:2008 `OFFSET ? ROWS FETCH NEXT ? ROWS ONLY` standard. Hibernate 6+ HQL supports single-argument `LIMIT` and ANSI `OFFSET ... FETCH NEXT`.
