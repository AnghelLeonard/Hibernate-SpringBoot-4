# Item 65: Why to Avoid PostgreSQL `(BIG)SERIAL` in Batching Inserts via Hibernate

## The Problem with `GenerationType.IDENTITY`

In PostgreSQL, `SERIAL` / `BIGSERIAL` (and `GENERATED AS IDENTITY` in PostgreSQL 10+) rely on an underlying sequence evaluated during row insertion (`DEFAULT nextval(...)`), behaving similarly to MySQL's `AUTO_INCREMENT`.

Using `GenerationType.IDENTITY` **silently disables JDBC insert batching** in Hibernate because Hibernate needs the generated primary key immediately upon `persist()` to register the entity in the Persistence Context:

```java
// AVOID THIS when batching inserts
@Entity
public class Author implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    ...
}
```

---

## Using `GenerationType.SEQUENCE` Instead

Unlike MySQL, PostgreSQL has a mature, native `SEQUENCE` engine. Switching to `GenerationType.SEQUENCE` allows Hibernate to pre-fetch blocks of primary keys ahead of time, keeping JDBC insert batching fully intact.

### Why Avoid `GenerationType.AUTO` or Unconfigured `SEQUENCE`?
- `GenerationType.AUTO` hides naming conventions, optimizer choices, and sequence strategies, making behavior less predictable across Hibernate versions.
- Default `@GeneratedValue(strategy = GenerationType.SEQUENCE)` uses an `allocationSize` of `50`:

```sql
CREATE SEQUENCE author_seq START WITH 1 INCREMENT BY 50
```

With an `allocationSize` of `50`, inserting 10,000 rows triggers ~200 `SELECT NEXTVAL('author_seq')` database round trips.

---

## Optimizing the Identifier-Fetching Process

Explicitly define `@SequenceGenerator` with a larger `allocationSize` (matching your bulk workload) to drastically cut down `SELECT NEXTVAL` round trips:

```java
@Entity
public class Author implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "author_seq_gen")
    @SequenceGenerator(
        name = "author_seq_gen",
        sequenceName = "author_seq",
        initialValue = 1,
        allocationSize = 500
    )
    private Long id;
    ...
}
```

Generated sequence DDL:

```sql
CREATE SEQUENCE author_seq START WITH 1 INCREMENT BY 500
```

### Round-Trip Impact (`SELECT NEXTVAL('author_seq')`)
- **1,000 inserts:** Drops from 21 sequence queries to **3 queries**.
- **10,000 inserts:** Drops from 201 sequence queries to **21 queries**.

> **Note:** `@SequenceGenerator` is a standard JPA annotation and does not expose Hibernate-specific sequence optimizers (`pooled`, `pooled-lo`, etc.), which require Hibernate's `@GenericGenerator` / `@SequenceStyleGenerator`.
