# Item 70: How to Delay Connection Acquisition Until It’s Really Needed

Hibernate can delay acquiring a physical database connection from the connection pool until the first SQL statement actually executes.

---

## Why Connections Are Acquired Early by Default

When a `@Transactional` method begins in a **resource-local** environment (single or multiple non-JTA data sources), Spring and Hibernate must ensure `autoCommit` is `false` so all statements execute atomically within a single transaction.

* **Default Behavior:** Hibernate immediately pulls a connection from HikariCP at transaction start just to check and disable `autoCommit`.
* **Performance Penalty:** If the service method runs slow non-database tasks (e.g., external API calls, file parsing, heavy calculations) before its first SQL query, that connection sits idle and unavailable to other threads (`active=1`).

> **Note:** In JTA environments, immediate acquisition does not occur because the JTA transaction manager handles `prepare` and `commit` calls.

---

## How to Enable Delayed Connection Acquisition

To prevent Hibernate from borrowing a connection early just to inspect `autoCommit`, disable auto-commit at the connection pool level and inform Hibernate:

1. **Disable auto-commit in HikariCP** (`application.properties`):
   ```properties
   spring.datasource.hikari.auto-commit=false
   ```
   Spring Boot auto-configuration detects this setting and automatically sets `hibernate.connection.provider_disables_autocommit=true` under the hood.

2. **Manual DataSource/EntityManagerFactory configuration:**
   If you configure your `DataSource` or `EntityManagerFactory` manually, you must explicitly set both:
   ```properties
   spring.jpa.properties.hibernate.connection.provider_disables_autocommit=true
   ```
   > **Warning:** Setting `provider_disables_autocommit=true` without actually disabling `autoCommit` on your connection pool causes every SQL statement to run in auto-commit mode, breaking transaction atomicity.

---

## Execution Comparison

```java
@Transactional
public void doTimeConsumingTask() throws InterruptedException {
    // Simulated non-database delay (40 seconds)
    Thread.sleep(40000);

    // Connection is acquired only at this point when enabled
    Author author = authorRepository.findById(1L).get();
    Thread.sleep(40000);
    author.setAge(44);
}
```

| Stage | Without Delay | With Delay (`auto-commit=false`) |
| :--- | :--- | :--- |
| Transaction starts | Connection acquired immediately (`active=1`) | No connection acquired (`active=0`) |
| During 40s pre-SQL sleep | Connection held idle (`active=1`) | Connection remains in pool (`idle=10/10`) |
| First SQL (`findById`) runs | Reuses held connection | Connection acquired on demand (`active=1`) |

### Edge Cases & Best Practices
* **Primary Key Generation on Save:** Calling `repository.save(entity)` as the first DB call will trigger immediate connection acquisition if using `GenerationType.IDENTITY` (must run `INSERT` immediately) or when `GenerationType.SEQUENCE` needs to fetch `SELECT nextval(...)`.
* **Architectural Best Practice:** Even with delayed acquisition enabled, decouple heavy non-database work into non-transactional methods and keep `@Transactional` boundaries strictly around database operations.

---

## Why to Avoid `DELAYED_ACQUISITION_AND_RELEASE_AFTER_TRANSACTION`

Configuring `spring.jpa.properties.hibernate.connection.handling_mode=DELAYED_ACQUISITION_AND_RELEASE_AFTER_TRANSACTION` bypasses Spring's declarative connection setup window:

* Declarative attributes like `@Transactional(readOnly = true, isolation = Isolation.SERIALIZABLE)` are **silently ignored** at the JDBC driver level because the physical connection is pulled after Spring's transaction setup phase has passed.
* If you need lazy connection acquisition alongside declarative `readOnly` or isolation flags, use Spring's `LazyConnectionDataSourceProxy` instead.
