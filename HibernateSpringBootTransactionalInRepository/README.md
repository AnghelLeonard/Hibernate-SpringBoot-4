# Item 75: Why and How to Use `@Transactional` in a Repository Interface

Properly scoping transactions in the data access layer directly dictates Online Transaction Processing (OLTP) throughput (Transactions Per Second) and latency. Because database connections and row-level locks are finite resources, holding transactions open across non-database logic degrades concurrency and performance.

---

## 1. Default Transactional Behavior in Spring Data JPA

While built-in methods inherited from `SimpleJpaRepository` (such as `findById()`, `findAll()`, `save()`, and `delete()`) carry default `@Transactional` configurations, **user-defined derived queries and `@Query` methods on repository interfaces are non-transactional by default**:

* **Read queries (`SELECT`):** Run without an explicit Spring transaction boundary, falling back to driver/pool auto-commit behavior or leaving connections in an unmanaged state that requires defensive pool rollbacks.
* **Modifying queries (`@Modifying` `UPDATE` / `DELETE`):** Throw `InvalidDataAccessApiUsageException` / `jakarta.persistence.TransactionRequiredException` if invoked without an active transaction.
* **Multiple repository calls in an unannotated service method:** Execute in separate physical transactions and separate Persistence Contexts, losing ACID unit-of-work guarantees and triggering extra round trips (e.g., `findById()` followed by `save()` executes two `SELECT`s and one `UPDATE` across two transactions).

---

## 2. Recommended Repository Interface Pattern

Follow the same pattern `SimpleJpaRepository` uses internally: declare `@Transactional(readOnly = true)` at the repository interface level and override it with plain `@Transactional` on data-modifying methods.

```java
@Repository
@Transactional(readOnly = true)
public interface AuthorRepository extends JpaRepository<Author, Long> {

    @Query("SELECT a FROM Author a WHERE a.name = ?1")
    Author fetchByName(String name);

    @Transactional
    @Modifying
    @Query("DELETE FROM Author a WHERE a.genre <> ?1")
    int deleteByNeGenre(String genre);
}
```

### How Propagation Interacts with the Service Layer
* **Single repository call from a non-transactional service method:** The transaction starts and commits strictly around that single SQL statement, preventing idle connection retention during slow service logic.
* **Multiple repository calls inside a `@Transactional` service method:** Under the default `Propagation.REQUIRED`, repository methods seamlessly join the existing service-level transaction and share the same `EntityManager` and database connection (`Participating in existing transaction`).

---

## 3. Anti-Patterns and Refactoring Strategies

### Avoid `@Transactional` on Controllers or Entire Service Classes
Never annotate `@Controller` / `@RestController` classes (or blindly annotate service classes) with `@Transactional`. HTTP parsing, validation, and JSON serialization keep the transaction and connection open for the entire request lifecycle.

### Avoid Interleaving Slow Logic Inside Transactions
Do not wrap slow I/O, remote calls, or heavy computations inside a `@Transactional` boundary:

```java
// Anti-pattern: holds a database connection open across remote calls and I/O
@Transactional
public void process() {
    loadData();
    performBusinessRules();
    callRemoteService();
    generatePdf();
    sendEmail();
    updateDatabase();
}
```

### Common Refactoring Scenarios

| Scenario | Recommended Approach |
| :--- | :--- |
| **Non-DB validation/work followed by `save()`** | Execute non-DB work *before* calling the repository `save()` method so no transaction is opened if an exception occurs. |
| **Cascading parent-child inserts (`CascadeType.ALL`)** | Calling `fooRepository.save(foo)` already executes all cascaded `INSERT`s within a single transaction; no extra service-level `@Transactional` is needed solely for the cascade. |
| **`SELECT` -> Long-Running Task -> `UPDATE`** | Drop the overarching `@Transactional` to allow two short transactions separated by the slow task, and protect against lost updates using `@Version` Optimistic Locking. |

---

## Key Takeaways

1. Annotate repository interfaces with `@Transactional(readOnly = true)` and override modifying `@Query` methods with `@Transactional`.
2. Combine this with delayed connection acquisition (`spring.datasource.hikari.auto-commit=false`).
3. Reserve service-method `@Transactional` annotations strictly for multi-statement ACID units of work, keeping non-database processing outside transaction boundaries.
