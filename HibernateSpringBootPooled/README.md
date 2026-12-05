# Item 79: How to Optimize Sequence Identifiers via Pooled (-lo) Algorithms

## Solving the `hi/lo` External System Problem
Both `pooled` (Hibernate's default when `allocationSize > 1`) and `pooled-lo` fix the duplicate ID collision issue from classic `hi/lo`. They do this by making the **database sequence itself** increment by the full `increment_size` (e.g., `INCREMENT BY 100`), keeping the database sequence aware of all reserved ranges.

```sql
CREATE SEQUENCE custom_pooled_sequence START WITH 1 INCREMENT BY 100;
```

## 1. The `pooled` Algorithm
* **How it works:** The value fetched from the database sequence acts as the **inclusive upper boundary** (`hi`). Hibernate generates IDs in memory from `(hi - increment_size) + 1` up to `hi`.
* **External systems:** Safe! If Hibernate holds `2..101`, the next `NEXTVAL` call from an external system returns `201`, avoiding collisions.

```java
@Id
@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "custom_pooled_sequence")
@SequenceGenerator(name = "custom_pooled_sequence", allocationSize = 100)
private Long id;
```

Or globally in `application.properties`:
```properties
spring.jpa.properties.hibernate.id.optimizer.pooled.preferred=pooled
```

## 2. The `pooled-lo` Algorithm
* **How it works:** The value fetched from the database sequence acts as the **inclusive lower boundary** (`lo`). If the sequence returns `1` with an increment of `100`, the sequence immediately jumps to `101` in the database, and Hibernate uses `1` through `100` in memory.
* **External systems:** Also completely safe! An external `NEXTVAL` call gets `101`.

```properties
spring.jpa.properties.hibernate.id.optimizer.pooled.preferred=pooled-lo
```

## Quick Takeaway
Prefer `pooled` or `pooled-lo` over classic `hi/lo`. They give you the exact same in-memory batching speed while remaining 100% safe when external scripts or services insert rows into the same table.
