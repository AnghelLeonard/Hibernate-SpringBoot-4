# Item 130: How to Implement Concurrent Table Based Queues via the `SKIP LOCKED` Option

* **Core Idea:** When multiple workers pull tasks from the same database table, `SKIP LOCKED` tells the database to skip rows already locked by another transaction and lock the next available ones, preventing workers from processing the same row twice.

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@QueryHints({
    @QueryHint(name = "jakarta.persistence.lock.timeout", value = "" + Timeouts.SKIP_LOCKED_MILLI)
})
public List<Book> findTop3ByStatus(BookStatus status, Sort sort);
```
