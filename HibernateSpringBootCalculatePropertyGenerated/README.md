# Item 89: Map Calculated Persistent Properties via `@Generated`

## Goal
Store a calculated value in a real database column and keep it updated automatically when rows are inserted or updated.

---

## 1. Java Entity Mapping (`@Generated`)
Use Hibernate's `@Generated` annotation to tell Hibernate that the database computes this column on `INSERT` and `UPDATE`. Mark the column as read-only in Java (`insertable = false, updatable = false`).

```java
@Entity
public class Book implements Serializable {
    private Double price;

    @Generated(event = {INSERT, UPDATE})
    @Column(insertable = false, updatable = false)
    private Double discounted;

    public Double getDiscounted() {
        return discounted;
    }
}
```

---

## 2. Where to Put the Formula?

### Bad Way: `columnDefinition` in Java (Avoid)
Putting SQL inside `@Column(columnDefinition = ...)` only works if Hibernate builds your tables (`ddl-auto=create`). It breaks database portability and should not be used in production.

```java
// Avoid in production!
@Generated(event = {INSERT, UPDATE})
@Column(insertable = false, updatable = false, 
        columnDefinition = "DOUBLE AS (price - price * 0.25)")
private Double discounted;
```

### Good Way: Database Generated Columns (Flyway / Liquibase)
Define the generated column directly in your SQL table script using migration tools like Flyway or Liquibase.

* **`VIRTUAL`:** Computed on the fly when read. Saves disk space. (Default in MySQL & PostgreSQL 18+).
* **`STORED`:** Saved to disk on insert/update. Takes disk space, allows indexes/unique constraints in PostgreSQL.

**PostgreSQL 18+ Example:**
```sql
CREATE TABLE "book" (
  "id"         BIGINT NOT NULL,
  "discounted" DOUBLE PRECISION GENERATED ALWAYS AS ("price" - "price" * 0.25),
  "price"      DOUBLE PRECISION NOT NULL,
  "isbn"       VARCHAR(255),
  "title"      VARCHAR(255),
  PRIMARY KEY ("id")
);
```

---

## 3. How It Works at Runtime
When you save or update a book, Hibernate automatically fetches the new calculated value back using `RETURNING`:

```sql
INSERT INTO book (isbn, price, title, id) VALUES (?, ?, ?, ?) RETURNING discounted
UPDATE book SET isbn=?, price=?, title=? WHERE id=? RETURNING discounted
```

---

## Quick Rule of Thumb
* **In-memory display:** Plain Java getter.
* **Read-only SQL calculation:** `@Formula`.
* **Filtering, sorting, or indexing in SQL:** Database generated column + `@Generated`.
