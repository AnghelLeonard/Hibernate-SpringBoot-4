# Item 28: How to Efficiently Fetch Spring Projections Including `*-to-One` Associations

## Overview
When projecting fields across a `*-to-One` relationship (e.g., `Book` -> `Author`), choosing the right projection structure determines whether Hibernate fetches extra columns or populates the Persistence Context.

## Comparison of Approaches
| Approach | SQL Columns Fetched | Persistence Context | Structure Preserved? |
| :--- | :--- | :--- | :--- |
| **Nested Closed Projection** | **All** columns of associated entity (`Author`) | Populated (`READ_ONLY`) | Yes (nested JSON) |
| **Simple Closed Projection** | **Only** requested columns | Bypassed (empty) | No (flat) |
| **Simple Open Projection (`@Value`)** | **Only** requested columns | Bypassed (empty) | Yes (via mapper bean) |
| **Java Record (Constructor / Custom)** | **Only** requested columns | Bypassed (empty) | Yes (nested records) |

## Recommended Java Record Pattern
```java
public record RecordBookSummary(String title, Integer rank, RecordAuthorSummary author) {
    public record RecordAuthorSummary(String name, String genre) {}

    public RecordBookSummary(String title, Integer rank, String name, String genre) {
        this(title, rank, new RecordAuthorSummary(name, genre));
    }
}

@Query("""
    SELECT b.title AS title, b.rank AS rank, a.name AS name, a.genre AS genre
    FROM Book b LEFT JOIN b.author a
    """)
List<RecordBookSummary> findByViaQueryRecordDto();
```
