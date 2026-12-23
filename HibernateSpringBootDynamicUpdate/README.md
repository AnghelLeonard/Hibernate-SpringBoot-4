# Item 127: How to Include in the `UPDATE` Statement Only the Modified Columns via Hibernate `@DynamicUpdate`

* **Core Idea:** By default, Hibernate updates every column on a table even if only one field changed. Adding `@DynamicUpdate` tells Hibernate to generate an `UPDATE` containing only the changed columns—useful for wide tables with large `TEXT`/`JSONB` fields or versionless optimistic locking, though it reduces JDBC batching and statement cache reuse.

```java
@Entity
@DynamicUpdate
public class Author implements Serializable { ... }
```

```sql
UPDATE author
SET last_active_at = ?, sell_rank = ?
WHERE id = ? AND last_active_at = ? AND sell_rank = ?;
```
