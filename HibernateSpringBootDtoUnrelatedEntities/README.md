# Item 38: How to Fetch DTOs from Unrelated Entities

## Overview
JPQL supports **ad-hoc joins** between entities that have no `@OneToMany`, `@ManyToOne`, or `@OneToOne` association mapped between them, using the `ON` clause just like standard SQL.

## Example
Assuming `Author` and `Book` share a `name` column without an explicit JPA association:
```java
@Repository
@Transactional(readOnly = true)
public interface AuthorRepository extends JpaRepository<Author, Long> {
    @Query("""
        SELECT a.name AS name, b.title AS title
        FROM Author a INNER JOIN Book b ON a.name = b.name
        WHERE b.price = ?1
        """)
    List<BookstoreDto> fetchAuthorNameBookTitleWithPrice(int price);
}
```
