# Item 74: Why You Should Avoid Time-Consuming Tasks in Post-Commits

Executing slow I/O, messaging, or remote API calls inside Spring post-commit hooks (`afterCommit()`) holds the physical JDBC connection open after the database commit, causing connection pool starvation.

---

## Root Cause: Spring's Commit Lifecycle

In Spring's `AbstractPlatformTransactionManager.processCommit()`, the physical database connection is released in the `finally` block **after** `triggerAfterCommit()` and `triggerAfterCompletion()` finish:

```java
private void processCommit(DefaultTransactionStatus status) throws TransactionException {
    try {
        prepareForCommit(status);
        triggerBeforeCommit(status);
        triggerBeforeCompletion(status);
        doCommit(status);
        triggerAfterCommit(status);      // <-- Connection is STILL held open here!
        triggerAfterCompletion(status);
    } finally {
        cleanupAfterCompletion(status);  // <-- Connection finally returns to pool here
    }
}
```

---

## Production Symptoms

* APM tools (Datadog, New Relic, Spring Boot Actuator) report that `getConnection()` accounts for **50% or more** of total request latency even though SQL queries execute in milliseconds.
* HikariCP pool stats show connections remaining `active` long after the `UPDATE`/`INSERT` SQL has committed ("connection leak by hangups").

---

## Example of What to Avoid

```java
@Transactional
public void updateAuthor() {
    TransactionSynchronizationManager.registerSynchronization(
        new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                // ANTI-PATTERN: Connection stays checked out of HikariCP during this slow task
                sendSlowJmsOrHttpNotification();
            }
        }
    );

    Author author = authorRepository.findById(1L).orElseThrow();
    author.setAge(40);
}
```

### Recommended Solutions
* **Asynchronous Execution:** Offload post-commit notifications or I/O to an `@Async` event listener (`@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)` paired with `@Async`).
* **Transactional Outbox Pattern:** Persist a pending task/event record inside the same database transaction and process it asynchronously with a background worker.
