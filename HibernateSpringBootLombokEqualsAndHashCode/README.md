# Item 80: How to Correctly Override `equals()` and `hashCode()`

## The Golden Rule for JPA Entities
An entity **must remain equal to itself across all Hibernate lifecycle states**: *transient (new)*, *managed*, *detached*, and *removed*. If you put a new entity into a `HashSet`, persist it, and check `set.contains(entity)`, it must still return `true`.

## Best Approaches (Use These)

### 1. Business Key or `@NaturalId` (Best Choice)
If your entity has a unique, immutable field (like `isbn` or `email`), use it in both `equals()` and `hashCode()`. Since it is set when the object is created, its hash never changes.

```java
@Override
public boolean equals(Object obj) {
    if (this == obj) return true;
    if (!(obj instanceof BusinessKeyBook)) return false;
    BusinessKeyBook other = (BusinessKeyBook) obj;
    return Objects.equals(isbn, other.getIsbn());
}

@Override
public int hashCode() {
    return Objects.hash(isbn);
}
```

### 2. Manually Assigned ID
Because you set the ID before persisting, `Objects.equals(id, other.getId())` and `Objects.hash(id)` stay consistent across all states.

### 3. Database-Generated ID (`IDENTITY` / `SEQUENCE`)
When an entity is new, `id` is `null`. Once saved, `id` becomes a number. To keep the hash bucket constant across that transition, return `getClass().hashCode()` from `hashCode()` and check `id != null` in `equals()`:

```java
@Override
public boolean equals(Object obj) {
    if (this == obj) return true;
    if (!(obj instanceof IdGenBook)) return false;
    IdGenBook other = (IdGenBook) obj;
    return id != null && id.equals(other.getId());
}

@Override
public int hashCode() {
    return getClass().hashCode();
}
```

## Approaches to Avoid
* **Default JVM `equals`/`hashCode`:** Fails once entities are detached or merged into new object references.
* **`Objects.hash(id)` on auto-generated IDs:** Breaks `HashSet` lookups after persist because the hash changes from `0` to the new ID's hash.
* **Lombok `@Data` or default `@EqualsAndHashCode`:** Includes mutable fields and auto-generated IDs, breaking collection consistency. Only use `@Getter` and `@Setter` on JPA entities.
