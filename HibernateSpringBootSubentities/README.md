# Item 24: How to Lazy Load Entity Attributes via Subentities

## Overview
As a simpler alternative to Bytecode Enhancement (Item 23), you can split a single database table into **shallow** and **deep** entities inheriting from a `@MappedSuperclass`.

## Implementation
```java
@MappedSuperclass
public class BaseAuthor implements Serializable {
    @Id
    private Long id;
    private Integer age;
    private String name;
    private String genre;
}

@Entity
@Table(name = "author")
public class AuthorShallow extends BaseAuthor {}

@Entity
@Table(name = "author")
public class AuthorDeep extends BaseAuthor {
    @Lob
    private byte[] avatar;
}
```

## Pros & Caveats
* **Pros:** Requires no build-time bytecode instrumentation and avoids Jackson serialization traps when returning `AuthorShallow`.
* **Critical Rule:** Both subentities **must** explicitly specify `@Table(name = "author")` so they map to the same underlying table.
* **Caveat:** Never load or modify both `AuthorShallow` and `AuthorDeep` for the same database row in the same Persistence Context—Hibernate treats them as distinct entity types, leading to a "last writer wins" overwrite during flush.
