# Item 73: How to Set and Verify Transaction Timeouts (and Automatic Rollback)

Setting transaction and query timeouts prevents hung database queries or lock contention from exhausting application threads and connection pools.

---

## Configuring Timeouts

| Scope | Configuration | Unit |
| :--- | :--- | :--- |
| **Method / Class** | `@Transactional(timeout = 10)` | Seconds |
| **Global Default** | `spring.transaction.default-timeout=10` | Seconds |
| **Programmatic** | `transactionTemplate.setTimeout(10)` | Seconds |
| **Hibernate Query Hint** | `@QueryHint(name = "org.hibernate.timeout", value = "10")` | Seconds |
| **JPA Query Hint** | `@QueryHint(name = "jakarta.persistence.query.timeout", value = "10000")` | Milliseconds |

---

## Why `Thread.sleep()` Fails to Test Timeouts Properly

Neither Spring nor Hibernate spawns a background watchdog thread to interrupt your JVM thread when a timeout expires. Instead, Hibernate checks the remaining transaction deadline and passes `Statement.setQueryTimeout()` **when a SQL statement is sent to the database**.

* Placing `Thread.sleep(15000)` **after** `saveAndFlush()` will still commit because all SQL work has already completed.
* Placing `Thread.sleep(15000)` **before** `saveAndFlush()` only tests Spring's application-side timer, not real database statement cancellation.

---

## Simulating Real Database Timeouts with `PG_SLEEP` / `SLEEP`

Use your database's native sleep function (`PG_SLEEP(n)` in PostgreSQL, `SLEEP(n)` in MySQL) to hold the database engine busy past the transaction timeout:

```java
@Repository
@Transactional(readOnly = true)
public interface AuthorRepository extends JpaRepository<Author, Long> {
    @NativeQuery(value = "SELECT PG_SLEEP(15)")
    void sleepQuery();
}
```

```java
@Transactional(timeout = 10)
public void newAuthor() {
    Author author = new Author();
    authorRepository.saveAndFlush(author);
    authorRepository.sleepQuery(); // Throws QueryTimeoutException at 10s
}
```

### Verifying Rollback in Logs
Enable debug logging in `application.properties` to confirm statement cancellation and transaction rollback:
```properties
logging.level.org.springframework.orm.jpa=DEBUG
logging.level.org.springframework.transaction=DEBUG
```
Expected log sequence upon expiration:
```text
Statement cancelled due to timeout or client request
Initiating transaction rollback
Rolling back JPA transaction on EntityManager [...]
Closing JPA EntityManager after transaction
```
