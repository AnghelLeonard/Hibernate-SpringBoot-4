# Item 110: How to Implement Pagination via `ROW_NUMBER()`

## Overview
Starting with Hibernate 6+, SQL window functions such as `ROW_NUMBER()` are natively supported in JPQL/HQL. You can combine `ROW_NUMBER() OVER (...)` with `COUNT(*) OVER()` in a subquery to retrieve both a page of DTOs and the total row count in a single database round-trip.

## JPQL / HQL Implementation
```java
public record AuthorDto(String name, Integer age, Long total) {}

@Query("""
        SELECT b.name AS name, b.age AS age, b.total AS total
        FROM (
            SELECT a.name AS name,
                   a.age AS age,
                   COUNT(*) OVER() AS total,
                   ROW_NUMBER() OVER (ORDER BY a.age ASC, a.id ASC) AS row_num
            FROM Author a
        ) b
        WHERE b.row_num BETWEEN ?1 AND ?2
        ORDER BY b.row_num ASC
        """)
List<AuthorDto> fetchPage(int start, int end);
```

## Performance Caveat
* **Still Offset-Style Behavior ($O(N)$ on Deep Pages):** Even though `ROW_NUMBER() ... BETWEEN ?1 AND ?2` avoids two separate queries, the database must still scan, order, and number every row up to `?2` on each request. For deep pagination on large tables, prefer keyset pagination (`WHERE (a.age, a.id) > (:lastAge, :lastId)`).
