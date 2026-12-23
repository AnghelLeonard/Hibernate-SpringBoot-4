# Item 113: How to Use `JOIN FETCH` and `Pageable`

## Overview
Combining `JOIN FETCH` (or `@EntityGraph`) with `Pageable` on a `@OneToMany` or `@ManyToMany` association triggers Hibernate's classic in-memory pagination pitfall (`HHH90003004`).

## Behavior Across Hibernate Versions
* **Before Hibernate 7.4 (Spring Boot <= 4.0):** Hibernate drops SQL `LIMIT`/`OFFSET` completely, loads the entire Cartesian product into JVM memory, slices in memory, and logs `HHH90003004: firstResult/maxResults specified with collection fetch; applying in memory!`.
* **Hibernate 7.4+ (Spring Boot 4.1+):** Hibernate can rewrite simple parent-ordered collection fetch joins into a derived table with native SQL `OFFSET ... FETCH FIRST` (injecting `WHERE EXISTS` for inner `JOIN FETCH`), though complex queries or child-column sorts can still fall back to memory.
* **Child-to-Parent (`@ManyToOne`):** Paginating from the child side (`Book` with `LEFT JOIN FETCH b.author`) has always applied SQL `OFFSET`/`FETCH FIRST` directly because each child has at most one parent.

## Safe Entity Graph / Fetch Join Example
```java
@EntityGraph(attributePaths = {"books"}, type = EntityGraph.EntityGraphType.FETCH)
@Query("SELECT a FROM Author a WHERE a.genre = ?1")
Page<Author> fetchWithBooksByGenre(String genre, Pageable pageable);
```
