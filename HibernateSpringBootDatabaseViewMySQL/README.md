# Item 119: How to Map a Database View

* **Core Idea:** Hibernate maps database views just like tables using `@Entity` and `@Id`. Always add `@Immutable` for read-only views so Hibernate does not try to modify them. Use `@View` (Hibernate 6.3+) only if you need Hibernate DDL tools to generate the view in tests.

```java
@Entity
@Immutable
@Table(name = "genre_and_title_view")
public class GenreAndTitleView implements Serializable {
    @Id
    private String title;
    private String genre;
    // getters
}
```
