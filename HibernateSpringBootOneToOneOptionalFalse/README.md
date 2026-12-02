# How to Optimize Bidirectional `@OneToOne` via `optional=false`

## The Problem
* In a bidirectional `@OneToOne` relationship, the foreign key resides in the child table.
* By default, `@OneToOne` has `optional = true`. When loading `N` parents, Hibernate ignores `FetchType.LAZY` and fires `N` extra `SELECT` queries against the child table to verify whether each child row exists.

## The Solution
* Set `optional = false` alongside `FetchType.LAZY` on the parent side.
* This guarantees to Hibernate that every parent has a corresponding child row, allowing it to safely generate an uninitialized lazy proxy without querying the child table.

## Best Practice (`@MapsId` + `optional = false`)
* **Without `@MapsId`:** `optional = false` prevents the `N+1` query on parent fetch, but accessing the child still queries by foreign key (`WHERE author_id = ?`).
* **With `@MapsId`:** Ensures the lazy proxy's ID matches the child's actual primary key, enabling direct PK lookups and First/Second-Level Cache hits.
* *(Note: If the child is truly optional in your domain, enable Hibernate Bytecode Enhancement with `enableLazyInitialization = true` instead.)*

## Example

```java
@Entity
public class Author implements Serializable {
    ...
    @OneToOne(
        mappedBy = "author",
        fetch = FetchType.LAZY,
        cascade = CascadeType.ALL,
        orphanRemoval = true,
        optional = false
    )
    private Book book;
    ...
}
```
