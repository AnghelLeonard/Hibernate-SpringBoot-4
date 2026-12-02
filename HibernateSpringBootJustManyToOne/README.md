# Item 3: How Efficient Is the Unidirectional `@ManyToOne`

The unidirectional `@ManyToOne` maps directly to the foreign key in the child table without maintaining a collection on the parent entity.

## Key Operations & Efficiency

* **Adding Children:** Using `getReferenceById()` assigns a lazy proxy to the child and executes a single `INSERT` without issuing a `SELECT` for the parent.
* **Fetching & Paging Children:** Querying children via JPQL (`WHERE b.author.id = :id`) executes a single `SELECT` and supports standard Spring Data `Pageable` pagination.
* **Deleting Children:** Removing a fetched child entity triggers a single `DELETE` statement without extra junction-table overhead.

## Reference Implementation

```java
@Entity
public class Author implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private Long id;
    private String name;
    private String genre;
    private int age;
}

@Entity
public class Book implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private Long id;
    private String title;
    private String isbn;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id", referencedColumnName = "id")
    private Author author;
}
```
