# Item 71: How `@Transactional(readOnly = true)` Really Works

Always wrap read operations in an explicit `@Transactional(readOnly = true)` boundary rather than executing queries in a non-transactional context.

---

## Why Explicit Transactions Matter for Reads

In a relational database, every SQL statement runs inside a physical transaction. Omitting `@Transactional` leaves transaction management to JDBC `autoCommit` defaults and introduces several drawbacks:

* **HikariCP Dirty-State Rollbacks:** If `autoCommit=false` is configured on the pool without a Spring transaction manager, returning a connection with an open implicit transaction can trigger a defensive `rollback()` round-trip by HikariCP.
* **No Read-Only Optimizations:** Spring cannot call `Connection.setReadOnly(true)` or instruct Hibernate to skip Dirty Checking.
* **No Consistent Isolation:** Multiple sequential reads cannot share a predictable isolation level or repeatable snapshot.
* **Accidental Writes:** Marking a class or method `@Transactional(readOnly = true)` signals intent to developers and prevents unintended DML modifications.

---

## Read-Write vs. Read-Only Persistence Context

When Hibernate loads an entity into the Persistence Context, it materializes the result set into a **hydrated (loaded) state snapshot** (`Object[]`). How Hibernate handles that snapshot depends on the transaction mode (Spring Framework 5.1+):

| Feature | Read-Write (`@Transactional`) | Read-Only (`@Transactional(readOnly = true)`) |
| :--- | :--- | :--- |
| **Entity Status** | `MANAGED` | `READ_ONLY` |
| **Loaded State Snapshot** | Retained in memory | **Discarded immediately (`null`)** |
| **Dirty Checking** | Enabled (compares entity vs. snapshot) | **Disabled** |
| **Versionless Optimistic Locking** | Enabled | Disabled |
| **Automatic Flush** | Enabled before commit | Disabled |
| **JDBC Connection** | Read-write mode | `conn.setReadOnly(true)` |

### Alternative Read-Only Hints
You can also enable read-only loading at the query or session level:
```java
// Repository query hint
@QueryHints(@QueryHint(name = org.hibernate.jpa.AvailableHints.HINT_READ_ONLY, value = "true"))

// Hibernate Session
Session session = entityManager.unwrap(Session.class);
session.setDefaultReadOnly(true);
```

---

## Read-Only Entities vs. DTO Projections

While `@Transactional(readOnly = true)` saves memory and CPU by discarding the hydrated snapshot, **DTO projections** (Spring interfaces or Java records) are even faster when you never intend to modify the data because the Persistence Context remains completely empty:

```java
public record AuthorDto(String name, Integer age) {}

@Repository
@Transactional(readOnly = true)
public interface AuthorRepository extends JpaRepository<Author, Long> {
    AuthorDto findTopByGenre(String genre);
}
```
