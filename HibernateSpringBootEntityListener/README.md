# Item 18: How to Set Up JPA Callbacks

## Lifecycle Callback Annotations
* **`@PrePersist` / `@PostPersist`:** Executed synchronously before/after `EntityManager#persist()` (and SQL `INSERT`).
* **`@PreUpdate` / `@PostUpdate`:** Executed before/after the database `UPDATE` operation.
* **`@PreRemove` / `@PostRemove`:** Executed synchronously before/after `EntityManager#remove()`.
* **`@PostLoad`:** Executed after an entity is loaded into the Persistence Context or refreshed.

## Internal Entity Callbacks
```java
@Entity
public class Author implements Serializable {
    @Id
    private Long id;

    @PrePersist
    private void prePersist() { /* logic before insert */ }

    @PostLoad
    private void postLoad() { /* logic after load */ }
}
```

## External Listener Class (`@EntityListeners`)
* Share callbacks across multiple entities by defining a listener class and attaching it via `@EntityListeners` (optionally on a `@MappedSuperclass`).

```java
public class BookListener {
    @PrePersist
    void onPrePersist(Book book) {
        System.out.println("Persisting: " + book);
    }
}

@MappedSuperclass
@EntityListeners(BookListener.class)
public abstract class Book implements Serializable {}
```
