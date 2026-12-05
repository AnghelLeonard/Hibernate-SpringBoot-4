# Item 86: Map Relationships in a Composite Key Using `@MapsId`

Sometimes a child entity's composite primary key includes a foreign key to a parent entity (for example, an `Author` identified by `(publisher_id, name)`).

## Why Putting `@ManyToOne` Inside `@Embeddable` Hurts Performance

If you place `@ManyToOne private Publisher publisher;` directly inside the `@Embeddable` key class, Hibernate has to load or construct the `Publisher` entity every time it builds `AuthorId`. This causes extra `SELECT` queries and risks triggering lazy-loading exceptions if `equals()` or `hashCode()` touches the proxy.

## The Better Solution: Scalar Key + `@MapsId`

Keep only raw scalar fields (like `Long`) inside `@Embeddable`, and put the `@ManyToOne` relationship on the main entity using `@MapsId`:

### 1. Keep `@Embeddable` Simple

```java
@Embeddable
public class AuthorId implements Serializable {

    @Column(name = "publisher")
    private Long publisherId;

    @Column(name = "name")
    private String name;

    public AuthorId() {}
    public AuthorId(Long publisherId, String name) {
        this.publisherId = publisherId;
        this.name = name;
    }
    // getters, setters, equals(), hashCode()
}
```

### 2. Bind the Relationship with `@MapsId`

```java
@Entity
public class Author implements Serializable, Persistable<AuthorId> {

    @EmbeddedId
    private AuthorId id = new AuthorId();

    @MapsId("publisherId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "publisher")
    private Publisher publisher;

    private String genre;

    @Transient
    private boolean isNew = true;

    @Override
    public AuthorId getId() { return id; }

    @Override
    public boolean isNew() { return isNew; }

    @PostPersist
    @PostLoad
    void markNotNew() { this.isNew = false; }
}
```

## Key Benefits

* **Zero extra `SELECT`s**: Hibernate fills `AuthorId.publisherId` directly from the foreign key column without fetching the `Publisher` row.
* **Safe hashing and logging**: Calling `hashCode()`, `equals()`, or `toString()` on `AuthorId` only touches a `Long`, never waking up a lazy proxy.
