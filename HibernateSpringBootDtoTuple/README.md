# Item 30: How to Fetch DTOs via a JPA `Tuple`

## Overview
`jakarta.persistence.Tuple` provides a type-safe, alias-aware alternative to `Object[]` for scalar projections without requiring a dedicated DTO class.

## Advantages Over `Object[]`
* **Retains Column Aliases:** Access values by alias (`tuple.get("name")`) instead of fragile array indices (`row[0]`).
* **Type-Safe Generics:** `tuple.get("name", String.class)` avoids manual casting and reduces `ClassCastException` risks.
* **Broad Compatibility:** Works with JPQL, Criteria API, and native SQL queries.

## Example
```java
@Repository
@Transactional(readOnly = true)
public interface AuthorRepository extends JpaRepository<Author, Long> {
    @Query("SELECT a.name AS name, a.age AS age FROM Author a")
    List<Tuple> fetchAuthors();
}

// Consuming the Tuple
for (Tuple author : authorRepository.fetchAuthors()) {
    String name = author.get("name", String.class);
    Integer age = author.get("age", Integer.class);
}
```
*(Note: Avoid using `Tuple` with Spring Data Query Builder methods like `findBy()`, as it will select all entity columns.)*
