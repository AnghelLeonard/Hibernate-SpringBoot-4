# Item 78: How to Optimize Sequence Identifiers via the hi/lo Algorithm

## Why Sequences & Optimizers Matter
When your database supports sequences (like PostgreSQL or Oracle), `GenerationType.SEQUENCE` is the best choice because it supports JDBC insert batching. Instead of hitting the database for every single ID, Hibernate uses in-memory optimizers to reserve a "bucket" of IDs in one database round trip.

Always pair `@GeneratedValue` with an explicit `@SequenceGenerator` so Hibernate doesn't fall back to unexpected defaults:

```java
@Entity
public class Author implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "author_seq_gen")
    @SequenceGenerator(
        name = "author_seq_gen",
        sequenceName = "author_seq",
        allocationSize = 50
    )
    private Long id;
}
```

## How the `hi/lo` Algorithm Works
The `hi/lo` optimizer fetches a `hi` value from a database sequence (which increments by `1`) and calculates a range of `lo` IDs in memory using the formula:
`[increment_size * (hi - 1) + 1, increment_size * hi]`

For example, if `incrementSize = 100` and the database returns `hi = 1`, Hibernate generates IDs `1` through `100` in memory without touching the database again until ID `101` is needed.

### Configuring `hi/lo` with `@IdGeneratorType`
Since `@GenericGenerator` is deprecated in Hibernate 6+, create a custom annotation linked to `SequenceStyleGenerator`:

```java
@IdGeneratorType(CustomIdGenerator.class)
@Retention(RetentionPolicy.RUNTIME)
@Target({FIELD, METHOD})
public @interface AuthorId {
    String sequenceName() default "custom_hilo_sequence";
    int initialValue() default 1;
    int incrementSize() default 100;
}

public class CustomIdGenerator extends SequenceStyleGenerator {
    // Pass SEQUENCE_PARAM, INITIAL_PARAM, INCREMENT_PARAM, and OPT_PARAM = "hilo"
}
```

## Watch Out for External Systems!
The database sequence only increments by `1` per `hi` fetch—it does not know that Hibernate is generating IDs up to `100` in memory. If an external app inserts a row using `NEXTVAL('custom_hilo_sequence')`, it will get `2`, causing a **duplicate primary key error**. Only use classic `hi/lo` when no external systems insert into that table.
