# Item 66: How to `JOIN FETCH` an `@ElementCollection` Collection

## Overview
When defining a unidirectional one-to-many association to a **Basic type** (e.g., `String`, `Integer`) or an **Embeddable type**, JPA provides `@ElementCollection`. These elements are stored in a separate collection table configured via `@CollectionTable`.

By default, `@ElementCollection` uses `FetchType.LAZY`. While changing this to `FetchType.EAGER` at the entity level is a code smell to avoid, you can load the collection eagerly on a per-query basis using **`JOIN FETCH`** in JPQL.

---

## Entity Mapping
Map the embeddable collection on the parent entity using `@ElementCollection` and `@CollectionTable`:

```java
@Entity
public class ShoppingCart implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String owner;

    @ElementCollection(fetch = FetchType.LAZY) // LAZY is default
    @CollectionTable(
        name = "shopping_cart_books",
        joinColumns = @JoinColumn(name = "shopping_cart_id")
    )
    private List<Book> books = new ArrayList<>();

    // getters and setters
}
```

### Database Schema Representation
* **`shopping_cart`**: `id` (PK), `owner`
* **`shopping_cart_books`**: `shopping_cart_id` (FK), `genre`, `isbn`, `price`, `title`

---

## Repository Queries with `JOIN FETCH`
Use `JOIN FETCH` in your Spring Data JPA repository to load both the `ShoppingCart` and its `books` collection in a single SQL `SELECT` statement:

```java
@Repository
@Transactional(readOnly = true)
public interface ShoppingCartRepository extends JpaRepository<ShoppingCart, Long> {

    @Query(value = "SELECT p FROM ShoppingCart p JOIN FETCH p.books")
    List<ShoppingCart> fetchShoppingCart();

    @Query(value = "SELECT p FROM ShoppingCart p JOIN FETCH p.books b WHERE b.price > ?1")
    List<ShoppingCart> fetchShoppingCartByPrice(int price);
}
```

---

## Generated SQL

### 1. `fetchShoppingCart()`
```sql
SELECT 
    sc1_0.id,
    b1_0.shopping_cart_id,
    b1_0.genre,
    b1_0.isbn,
    b1_0.price,
    b1_0.title,
    sc1_0.owner 
FROM shopping_cart sc1_0 
JOIN shopping_cart_books b1_0 ON sc1_0.id = b1_0.shopping_cart_id
```

### 2. `fetchShoppingCartByPrice(int price)`
```sql
SELECT 
    sc1_0.id,
    b1_0.shopping_cart_id,
    b1_0.genre,
    b1_0.isbn,
    b1_0.price,
    b1_0.title,
    sc1_0.owner 
FROM shopping_cart sc1_0 
JOIN shopping_cart_books b1_0 ON sc1_0.id = b1_0.shopping_cart_id 
WHERE b1_0.price > ?
```

---

## Key Takeaways
* Keep `@ElementCollection` configured with `FetchType.LAZY` on the entity.
* Use `JOIN FETCH` in JPQL queries whenever you need the parent entity and its element collection loaded together in a single database round trip.
