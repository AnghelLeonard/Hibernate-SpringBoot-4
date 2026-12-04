# Item 68: When and Why to Use `@OrderColumn` with `@ElementCollection`

## Overview
Without an index column, modifying an `@ElementCollection` mapped as a `List` causes Hibernate to **delete all rows** belonging to the parent entity in the collection table and **re-insert** the entire collection on every single addition or removal. Adding **`@OrderColumn`** introduces an explicit index column so Hibernate can target individual positions via `UPDATE`, `INSERT`, and `DELETE` statements.

---

## 1. The Problem: `@ElementCollection` Without `@OrderColumn`

```java
@ElementCollection
@CollectionTable(
    name = "shopping_cart_books",
    joinColumns = @JoinColumn(name = "shopping_cart_id")
)
@Column(name = "title")
private List<String> books = new ArrayList<>();
```

### Adding an Item (`add(0, "Modern history")`)
Because rows in `shopping_cart_books` lack a primary key or position index, Hibernate wipes and rebuilds the entire collection for `shopping_cart_id = 1`:

```sql
DELETE FROM shopping_cart_books WHERE shopping_cart_id = ?
INSERT INTO shopping_cart_books (shopping_cart_id, title) VALUES (?, ?) -- Modern history
INSERT INTO shopping_cart_books (shopping_cart_id, title) VALUES (?, ?) -- A History of Ancient Prague
INSERT INTO shopping_cart_books (shopping_cart_id, title) VALUES (?, ?) -- Carrie
INSERT INTO shopping_cart_books (shopping_cart_id, title) VALUES (?, ?) -- The Beatles Anthology
```

### Removing an Item (`remove(0)`)
Similarly, removing a single item deletes all rows and re-inserts the remaining ones:

```sql
DELETE FROM shopping_cart_books WHERE shopping_cart_id = ?
INSERT INTO shopping_cart_books (shopping_cart_id, title) VALUES (?, ?) -- Carrie
INSERT INTO shopping_cart_books (shopping_cart_id, title) VALUES (?, ?) -- The Beatles Anthology
```

---

## 2. The Optimization: Adding `@OrderColumn`

```java
@Entity
public class ShoppingCart implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String owner;

    @ElementCollection
    @OrderColumn(name = "index_no")
    @CollectionTable(
        name = "shopping_cart_books",
        joinColumns = @JoinColumn(name = "shopping_cart_id")
    )
    @Column(name = "title")
    private List<String> books = new ArrayList<>();
}
```

This adds an `index_no` column (`0, 1, 2, ...`) to `shopping_cart_books` so Hibernate can address rows by `(shopping_cart_id, index_no)`.

---

## SQL Comparison: Without vs. With `@OrderColumn`

Starting from a cart with 3 books (`index_no` 0, 1, 2):

| Operation | Without `@OrderColumn` | With `@OrderColumn` |
| :--- | :--- | :--- |
| **Add to beginning** (`index 0`) | 1 `DELETE` + 4 `INSERT`s (5 statements) | 3 `UPDATE`s (shift down) + 1 `INSERT` at `index 3` (4 statements) |
| **Add to middle** (`index 1`) | 1 `DELETE` + 4 `INSERT`s (5 statements) | 2 `UPDATE`s (shift down) + 1 `INSERT` at `index 3` (3 statements) |
| **Add to end** (`tail`) | 1 `DELETE` + 4 `INSERT`s (5 statements) | **1 `INSERT`** at `index 3` (1 statement) |
| **Remove first** (`index 0`) | 1 `DELETE` + 2 `INSERT`s (3 statements) | 1 `DELETE` (`index 2`) + 2 `UPDATE`s (shift up) (3 statements) |
| **Remove middle** (`index 1`) | 1 `DELETE` + 2 `INSERT`s (3 statements) | 1 `DELETE` (`index 2`) + 1 `UPDATE` (shift up) (2 statements) |
| **Remove last** (`tail`) | 1 `DELETE` + 2 `INSERT`s (3 statements) | **1 `DELETE`** at `index 2` (1 statement) |

---

## Key Takeaways
* **`@OrderColumn` shines at the tail:** Adding or removing elements at the end of the `List` executes a single `INSERT` or `DELETE` without touching existing rows.
* **Head/middle shifts still cost updates:** Inserting or deleting near the beginning or middle still triggers `UPDATE` statements to shift subsequent `index_no` values.
* **When to avoid `@ElementCollection`:** Use `@ElementCollection` only for small, rarely modified collections. If the collection changes frequently, model it as a bidirectional `@OneToMany` entity association instead. *(Note: Unidirectional `@OneToMany` and `List`-based `@ManyToMany` mappings exhibit the same delete-and-reinsert behavior.)*
