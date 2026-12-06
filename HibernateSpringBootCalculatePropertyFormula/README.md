# Item 88: Map Calculated Non-Persistent Properties

## Goal
Calculate a field in Java (like a 25% discount) using data from existing database columns without saving that new field to the database.

---

## 1. Quick JPA Approach (`@Transient` on Getter)
Put `@Transient` on the getter method. Java calculates the value every time you call the method.

* **Pros:** Very simple to write.
* **Cons:** Slow if the math is hard or if you call the getter many times.

```java
@Transient
public Double getDiscounted() {
    return this.price - this.price * 0.25;
}
```

---

## 2. Better JPA Approach (`@PostLoad`)
Put `@Transient` on the field and calculate the value once right after loading the entity from the database.

* **Pros:** Fast, because the math happens only once when the row is loaded.
* **Cons:** Requires a bit more code.

```java
@Entity
public class Book implements Serializable {
    private Double price;

    @Transient
    private Double discounted;

    public Double getDiscounted() {
        return discounted;
    }

    @PostLoad
    private void postLoad() {
        this.discounted = this.price - this.price * 0.25;
    }
}
```

---

## 3. Hibernate Approach (`@Formula`)
Write an SQL expression inside `@Formula`. The database calculates the value during the `SELECT` query.

* **Important:** Use **database column names** (not Java field names) inside the formula.
* **Pros:** Computed directly by the database at query time.
* **Cons:** Specific to Hibernate (not standard JPA).

```java
@Entity
public class Book implements Serializable {
    private Double price;

    @Formula("price - price * 0.25")
    private Double discounted;

    @Transient
    public Double getDiscounted() {
        return discounted;
    }
}
```

**Generated SQL:**
```sql
SELECT b1_0.id, b1_0.price - b1_0.price * 0.25, b1_0.isbn, b1_0.price, b1_0.title 
FROM book b1_0
```

---

## Summary
* Use **Java getters** or **`@PostLoad`** for simple in-memory display.
* Use **`@Formula`** when you want the database to compute a read-only value in SQL.
