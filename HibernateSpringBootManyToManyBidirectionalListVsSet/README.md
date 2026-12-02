# Item 5: Why `Set` Is Better than `List` in `@ManyToMany`

Hibernate internally models a `@ManyToMany` relationship as two unidirectional `@OneToMany` links pointing to the junction table.

## Key Differences

* **Why `List` Fails at Scale:** Removing a single element from a `List` forces Hibernate to `DELETE` all rows for that parent in the junction table and `INSERT` the remaining ones back.
* **Why `Set` Wins:** Using `Set` allows Hibernate to execute a single targeted `DELETE FROM author_book WHERE author_id = ? AND book_id = ?` statement.
* **Preserving Order with `Set`:** Annotate the collection with `@OrderBy` (e.g., `@OrderBy("name DESC")`) to sort via SQL `ORDER BY`, and initialize the field with `new LinkedHashSet<>()` to preserve insertion order in the transient state.

## Ordered `Set` Example

```java
@ManyToMany(mappedBy = "books")
@OrderBy("name DESC")
private Set<Author> authors = new LinkedHashSet<>();
```
