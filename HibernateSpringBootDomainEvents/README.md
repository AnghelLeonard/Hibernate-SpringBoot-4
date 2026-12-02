# Item 17: The Best Way to Publish Domain Events from JPA Entities

## Overview
* Spring Data's `AbstractAggregateRoot` (or `@DomainEvents` and `@AfterDomainEventPublication`) lets entities register domain events that are automatically published when a Spring Data repository `save()` method commits.
* *(Note: In strict DDD, keep domain aggregates separate from persistence `@Entity` classes if strict decoupling is required.)*

## Transaction & Connection Pool Pitfalls
* By default, `@TransactionalEventListener` runs synchronously in `AFTER_COMMIT` on the caller thread. Although the transaction has committed, the database connection and Persistence Context remain open until resource cleanup, and any `save()` inside the listener will **not** issue an `UPDATE`.
* Adding `@Transactional(propagation = Propagation.REQUIRES_NEW)` synchronously holds **two** database connections open simultaneously during slow tasks.

## Recommended Pattern (`@Async` + `REQUIRES_NEW`)
* Enable `@EnableAsync` and annotate the listener with `@Async`, `@TransactionalEventListener`, and `@Transactional(propagation = Propagation.REQUIRES_NEW)` (along with lazy connection acquisition) so the caller returns immediately and the background worker acquires a connection only when writing.

```java
@Async
@TransactionalEventListener
@Transactional(propagation = Propagation.REQUIRES_NEW)
public void handleCheckReviewEvent(CheckReviewEvent event) {
    // Runs on a separate worker thread after the parent transaction commits
}
```

## Key Guidelines
* **Async non-DB tasks:** Omit `@Transactional` completely.
* **Async read-only DB tasks:** Use `@Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)`.
* **Never use `@Async` with `BEFORE_COMMIT`:** Execution is not guaranteed to finish before the parent transaction commits.
* **Explicit `save()` required:** Events only publish when a Spring Data repository saving method is called.
