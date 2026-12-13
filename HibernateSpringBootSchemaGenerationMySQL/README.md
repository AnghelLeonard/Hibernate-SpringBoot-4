# Item 99: How to Enable Hibernate Envers Auditing

## What It Means
While basic auditing only keeps the *latest* timestamp and user, **Hibernate Envers** keeps a full version history of every change (`INSERT`, `UPDATE`, `DELETE`) in separate audit tables. This lets you query how any entity looked at any point in time.

## Key Takeaways
* Add `hibernate-envers` to `pom.xml` and annotate entities with `@Audited` (and optionally `@AuditTable`).
* Envers records every transaction in a `revinfo` table and entity snapshots in `*_audit` tables (`revtype`: `0` = ADD, `1` = MOD, `2` = DEL).
* Use `AuditReaderFactory.get(entityManager)` to query historical snapshots.
* **Strategy trade-off:** `DefaultAuditStrategy` is faster for writes (single `INSERT`), while `ValidityAuditStrategy` is much faster for historical reads (avoids `SELECT MAX(rev)` subqueries by maintaining a `revend` column).

## Code Examples

### 1. Mark Entities as Audited
```java
@Entity
@Audited
@AuditTable("author_audit")
public class Author implements Serializable {
    // fields, getters, setters
}
```

### 2. Query Historical Snapshots with `AuditReader`
```java
AuditReader reader = AuditReaderFactory.get(entityManager);

// Get all Book instances as they existed at revision #3
List<Book> booksAtRev3 = reader.createQuery()
    .forEntitiesAtRevision(Book.class, 3)
    .getResultList();

// Get all audited revisions of Book
List<Book> allRevisions = reader.createQuery()
    .forRevisionsOfEntity(Book.class, true, true)
    .getResultList();
```

### 3. Enable `ValidityAuditStrategy` (`application.properties`)
```properties
spring.jpa.properties.org.hibernate.envers.audit_strategy=org.hibernate.envers.strategy.ValidityAuditStrategy
```
