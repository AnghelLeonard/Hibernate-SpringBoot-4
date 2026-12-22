# Item 102: When and Why Offset Pagination May Become a Performance Penalty

## Overview
Offset pagination (`LIMIT` / `OFFSET` or `OFFSET ... FETCH`) is supported out of the box in Spring Data via `Page<T>` and `Slice<T>`. While easy to implement and fast on small datasets, it degrades as tables grow and users navigate deeper into result sets.

## How Offset Index Traversal Works
* **Linear Degradation ($O(M + K)$):** Even with a supporting B-tree index on the sort column, the database must traverse, count, and discard all $M$ preceding `OFFSET` rows before returning the requested $K$ rows.
* **Keyset Comparison ($O(\log N + K)$):** Keyset pagination jumps directly to the last seen cursor via the B-tree index and reads only the next $K$ entries, maintaining nearly constant latency across deep pages.

## Pros and Cons of Offset Pagination

### Pros
* **Arbitrary Page Jumps:** Allows jumping directly to any page number (e.g., Page 42), making it suitable for small datasets and admin back-office UIs.
* **Simplicity:** Straightforward to understand and implement using Spring Data's `Pageable`.

### Cons
* **Page-Boundary Drift:** Because offset relies on row positions, concurrent inserts or deletes shift rows—causing users to see duplicate items or miss items across page transitions.
* **Expensive `COUNT(*)` Queries:** Calculating total pages (`Page<T>`) triggers an extra `SELECT COUNT(*)` on every request, creating a major bottleneck on large tables in MVCC databases (such as PostgreSQL and MySQL InnoDB).
* **Linear Slowdown at Scale:** Deep offsets force the database to scan and discard large numbers of skipped rows.

## Best Practices in Spring Boot
* **Always Specify a Deterministic `Sort`:** Never omit `ORDER BY` (and include a unique tie-breaker such as `id`).
* **Filter Aggressively:** Provide strong search/filtering criteria so users rarely need to paginate beyond 3–5 pages.
* **Use Stable DTO Serialization:** Avoid serializing `PageImpl` directly; configure `PagedModel` via `spring.data.web.pageable.page-serialization-mode=via_dto` or `@EnableSpringDataWebSupport(pageSerializationMode = VIA_DTO)`.
* **Override Slow `countQuery`:** Strip unnecessary `JOIN`s from custom `@Query` count projections when safe to do so.

## Quick Reference
```java
@GetMapping("/authors")
public ResponseEntity<Page<Author>> fetchAuthors(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @SortDefault(sort = "age", direction = Sort.Direction.DESC) Sort sort) {
    return ResponseEntity.ok(bookstoreService.fetchNextPage(page, size, sort));
}
```
