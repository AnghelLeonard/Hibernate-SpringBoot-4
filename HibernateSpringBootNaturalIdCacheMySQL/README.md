# Item 82: Use `@NaturalIdCache` to Skip Extra Database Queries

When you look up an entity by its `@NaturalId`, Hibernate 5.5+ runs a single `SELECT` query. You can skip even that query by storing the natural ID and the entity in the Second-Level Cache (L2).

## How Caching Works

* **`@NaturalIdCache`**: Caches the mapping between the natural ID (like an ISBN) and the entity's primary key (`id`).
* **`@Cache`**: Caches the actual entity data in L2.
* **`CacheConcurrencyStrategy.READ_WRITE`**: Best choice for entities that change occasionally. It uses soft locks to keep data safe without heavy overhead.

```java
@Entity
@Cacheable
@NaturalIdCache(region = "BookIsbn")
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE, region = "Book")
public class Book implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    private int price;

    @NaturalId(mutable = false)
    @Column(nullable = false, updatable = false, unique = true, length = 50)
    private String isbn;
}
```

## `IDENTITY` vs. `SEQUENCE` Caching Behavior

How the entity enters the cache depends on your ID generator:

| Generator | Behavior on Save (`persist`) | First Lookup by Natural ID |
| :--- | :--- | :--- |
| **`IDENTITY`** (MySQL) | Only caches `isbn -> id` (ID isn't known until after `INSERT`). | Hits cache for `id`, runs 1 `SELECT` to load the entity, then caches it (**read-through**). |
| **`SEQUENCE`** (PostgreSQL) | Caches both `isbn -> id` and the full `Book` entity right away (**write-through**). | **0 database queries**—reads everything straight from L2 cache. |

## Fetching from Cache

```java
// With SEQUENCE + L2 cache, this triggers zero SQL statements
Optional<Book> foundBook = bookRepository.findBySimpleNaturalId("001-AR");
```
