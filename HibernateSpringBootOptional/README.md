# Item 13: How to Use `Optional` in the Persistence Layer

## Overview
* `Optional` is designed strictly as a method return type to represent "no result" clearly and avoid `NullPointerException`.

## Best Practices in Entities
* **Do NOT use `Optional` for:**
  * Entity fields (`Optional` is not `Serializable`)
  * Constructor or setter parameters
  * Getters returning primitive types, collections, or primary keys (`@Id`)
* **DO use `Optional` for:** Getters of nullable attributes or optional associations.

```java
@Entity
public class Book implements Serializable {
    private String title;
    private String isbn;

    @ManyToOne(fetch = FetchType.LAZY)
    private Author author;

    public Optional<String> getTitle() { return Optional.ofNullable(title); }
    public Optional<String> getIsbn() { return Optional.ofNullable(isbn); }
    public Optional<Author> getAuthor() { return Optional.ofNullable(author); }
}
```

## Best Practices in Repositories
* `Optional` works seamlessly as a return type for derived queries, `@Query` (JPQL), and `@NativeQuery`:

```java
public interface AuthorRepository extends JpaRepository<Author, Long> {
    Optional<Author> findByName(String name);

    @Query("SELECT a.genre FROM Author a WHERE a.name = ?1")
    Optional<String> fetchGenreByName(String name);

    @NativeQuery(value = "SELECT a.genre FROM author a WHERE a.name = ?1")
    Optional<String> fetchGenreByNameNative(String name);
}
```
