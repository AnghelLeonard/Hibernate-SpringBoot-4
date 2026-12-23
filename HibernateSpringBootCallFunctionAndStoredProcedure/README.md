# Item 118: How to Call a Function / Stored Procedure

* **Core Idea:** Keep heavy data processing in the database. In PostgreSQL, prefer `FUNCTION` when returning scalars, rows, or tables, and reserve `PROCEDURE` for routines that need internal `COMMIT` / `ROLLBACK` transaction control.
* **Transaction rule:** Procedures with internal commits must run outside an active transaction (`Propagation.NOT_SUPPORTED`).

```java
@NativeQuery(value = "SELECT * FROM fetch_author_by_genre_func(:p_genre)")
List<Author> fetchAuthorByGenreFunc(@Param("p_genre") String genre);

@Transactional(propagation = Propagation.NOT_SUPPORTED)
@NativeQuery(value = "CALL migrate_author_genre_in_batches(:oldGenre, :newGenre, :minAge, :batchSize, NULL)")
Integer migrateAuthorGenreInBatches(
        @Param("oldGenre") String oldGenre,
        @Param("newGenre") String newGenre,
        @Param("minAge") int minAge,
        @Param("batchSize") int batchSize);
```
