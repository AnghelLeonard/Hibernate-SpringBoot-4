# Item 26: How to Add an Entity in a Spring Projection

## Overview
When you need read-only scalar columns from one table alongside a **managed entity** from another table (so modifications to that entity are automatically persisted via Dirty Checking), you can embed the entity directly inside a Spring projection or Java record.

## Materialized Association Example
```java
public interface Bookstore {
    Author getAuthor();
    String getTitle();
}

@Repository
@Transactional(readOnly = true)
public interface AuthorRepository extends JpaRepository<Author, Long> {
    @Query("SELECT a AS author, b.title AS title FROM Author a JOIN a.books b")
    List<Bookstore> fetchAll();
}
```

## Unrelated Entities (Ad-Hoc Join)
```java
@Query("SELECT a AS author, b.title AS title FROM Author a JOIN Book b ON a.genre = b.genre")
List<Bookstore> fetchAllByGenre();
```

## Behavior in Read-Write Transactions
When called inside a read-write `@Transactional` method, the returned `Author` instances are **managed** by Hibernate, so calling `dto.get(0).getAuthor().setGenre("Poetry")` automatically triggers an `UPDATE` at flush time.
