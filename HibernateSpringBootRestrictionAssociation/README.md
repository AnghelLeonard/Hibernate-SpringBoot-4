# Item 7: How to Filter Associations via a Hibernate-Specific `@SQLRestriction` Annotation

## Overview
* Replaces the deprecated `@Where` annotation (and `@WhereJoinTable` is replaced by `@SQLJoinTableRestriction` in Hibernate 6.3) to statically filter entities or associations via a hardcoded SQL `WHERE` clause.
* Supports dialect-specific overrides via `DialectOverride.SQLRestriction`.

## When to Use
* Ideal for static filtering (e.g., soft deletes or splitting active vs. discontinued items) when `JOIN FETCH WHERE` or `@NamedEntityGraph` is not suitable.

## Limitations & Trade-offs
* **Static & Global:** Always applied and cannot be disabled or parameterized. For dynamic filtering, use `@FilterDef`/`@Filter` or Spring Data `Specification`.
* **Lazy Fetching Overhead:** Triggers a separate `SELECT` query per filtered collection after fetching the parent entity. Prefer `JOIN FETCH WHERE` if you need parent and child entities in a single query.

## Example

```java
@Entity
public class Author implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    private Long id;
    private String name;
    private String genre;
    private Integer age;

    @OneToMany(cascade = CascadeType.ALL, mappedBy = "author", orphanRemoval = true)
    private List<Book> books = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, mappedBy = "author", orphanRemoval = true)
    @SQLRestriction("discontinued = false")
    private List<Book> availableBooks = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, mappedBy = "author", orphanRemoval = true)
    @SQLRestriction("discontinued = true")
    private List<Book> notAvailableBooks = new ArrayList<>();
}
```
