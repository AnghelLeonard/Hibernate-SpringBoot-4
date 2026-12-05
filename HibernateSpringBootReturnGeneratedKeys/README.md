# Item 77: Why to Avoid the Hibernate AUTO Generator Type in MySQL

## The Core Problem
Using `@GeneratedValue(strategy = GenerationType.AUTO)` in production is risky because it relies on framework defaults that can change across Hibernate versions. Worse, in **MySQL**, `AUTO` falls back to the `TABLE` generator (`author_auto_seq`), which is very slow and requires three SQL queries (`SELECT FOR UPDATE`, `UPDATE`, and `INSERT`) just to save one row.

```java
// AVOID THIS IN MYSQL
@Entity
public class AuthorAuto implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long id;
}
```

## Better Alternatives

### 1. Use `IDENTITY` (for single inserts)
`GenerationType.IDENTITY` uses MySQL's `AUTO_INCREMENT` and needs only a single `INSERT` statement. However, Hibernate disables JDBC insert batching when using `IDENTITY`.

```java
@Entity
public class AuthorIdentity implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
}
```

### 2. Use Manually Assigned IDs (when you need batching)
If you assign IDs yourself before saving, Spring Data JPA's `save()` calls `entityInformation.isNew(entity)`. By default, if `id` is not null, Spring assumes the entity already exists and runs an extra `SELECT` before inserting. To skip that useless `SELECT` during batch inserts, use one of these three tricks:

* **Add `@Version`:** If `version` is `null`, Spring knows the row is new and runs only `INSERT`.
```java
@Entity
public class AuthorVersion implements Serializable {
    @Id
    private Long id;

    @Version
    private Integer version;
}
```

* **Implement `Persistable<ID>`:** Track the new state manually with a `@Transient` boolean flag so Spring skips the `SELECT`.
```java
@Entity
public class AuthorPersistable implements Serializable, Persistable<Long> {
    @Id
    private Long id;

    @Transient
    private boolean isNew = true;

    @Override
    public boolean isNew() {
        return isNew;
    }

    @PostLoad
    @PostPersist
    public void markNotNew() {
        this.isNew = false;
    }
}
```

* **Use Hypersistence Utils:** Replace `JpaRepository` with `BaseJpaRepository` to call explicit `persist()` and `persistAll()` methods directly.
