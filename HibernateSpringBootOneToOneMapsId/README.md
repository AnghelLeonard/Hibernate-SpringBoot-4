# Item 8: How to Optimize Unidirectional/Bidirectional `@OneToOne` via `@MapsId`

## The Problem
* **Regular Unidirectional `@OneToOne`:** The parent entity does not know the child's ID, forcing an extra JPQL query (`WHERE b.author = ?1`) and bypassing the Second-Level Cache.
* **Regular Bidirectional `@OneToOne`:** Fetching the parent triggers an unwanted secondary `SELECT` for the child—even with `FetchType.LAZY` and `optional = false`—because Hibernate needs to check whether the child reference should be `null` or a proxy.

## The Solution (`@MapsId`)
* Shares the primary key between the parent (`author.id`) and child (`book.author_id`) tables.
* Eliminates the need for `@GeneratedValue` on the child entity since Hibernate automatically populates it from the parent's ID.

## Key Benefits
* Eliminates unnecessary secondary queries when fetching the parent.
* Enables direct child lookups via `author.getId()`, utilizing First- and Second-Level Caches.
* Reduces database memory footprint by eliminating separate PK and FK indexes.

## Example

```java
@Entity
public class Book implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    private Long id;

    private String title;
    private String isbn;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id")
    private Author author;
}
```
