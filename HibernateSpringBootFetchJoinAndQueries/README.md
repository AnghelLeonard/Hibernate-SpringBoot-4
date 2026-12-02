# Item 44: Hibernate-Specific @Fetch(FetchMode.JOIN) and N+1

* Hibernate's `@Fetch(FetchMode.JOIN)` only works for direct ID lookups (`findById()`).
* For JPQL or derived queries like `findAll()`, Hibernate **ignores** `FetchMode.JOIN` and falls back to `FetchMode.SELECT`, causing **N+1** queries.
* **Best Practice:** Keep associations `FetchType.LAZY` and use `JOIN FETCH` or `@EntityGraph` on repository query methods instead.
