# Item 25: How to Fetch DTOs via Spring Projections / Java Records

## Overview
For read-only data that will never be modified, fetch **DTOs** (Spring interface projections, classes, or Java records) rather than entities. DTOs select only required columns and bypass the Persistence Context completely, avoiding hydration and Dirty Checking overhead.

## Closed Interface Projections vs. Java Records
* **Interface Projection:** Spring generates a dynamic proxy around the result. Cannot override `equals()`/`hashCode()`. If queried with `SELECT a` (full entity), Hibernate still manages the entity in the Persistence Context.
* **Java Record / Class Projection:** Immutable, standalone objects completely outside the Persistence Context, with built-in `equals()`, `hashCode()`, and `toString()`.

```java
public record AuthorNameAge(String name, Integer age) {}

@Repository
@Transactional(readOnly = true)
public interface AuthorRepository extends JpaRepository<Author, Long> {
    List<AuthorNameAge> findByGenreOrderByName(String genre, Limit limit);
}
```

## Advanced Projection Techniques
* **Reusing a Broad Interface Projection:** Define one interface with getters for the largest query, set `spring.jackson.default-property-inclusion=NON_NULL`, and reuse it for queries selecting column subsets.
* **Avoid `@JsonView` for Layered APIs:** `@JsonView` still fetches *all* columns from the database and discards unused fields in memory.
* **Dynamic Projections:** Pass `Class<T> type` to a single repository method to dynamically fetch either an entity or different DTO projections:
  ```java
  <T> T findByName(String name, Class<T> type);
  ```
