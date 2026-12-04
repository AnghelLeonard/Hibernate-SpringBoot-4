# Item 67: How to Project an `@ElementCollection` into a DTO

## Overview
When you only need a read-only subset of columns from a parent entity and its `@ElementCollection`, fetching full managed entities adds unnecessary memory and Persistence Context overhead. Instead, you can combine a standard JPQL **`JOIN`** with **Spring Data interface projections** or **Java records** to fetch only the required columns.

---

## Entity Mapping
```java
@Entity
public class ShoppingCart implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String owner;

    @ElementCollection(fetch = FetchType.LAZY) // lazy is default
    @CollectionTable(
        name = "shopping_cart_books",
        joinColumns = @JoinColumn(name = "shopping_cart_id")
    )
    private List<Book> books = new ArrayList<>();

    // getters and setters
}
```

---

## DTO / Projection Definitions

### Option 1: Spring Data Interface Projection
```java
public interface ShoppingCartDto {
    String getOwner();
    String getTitle();
    Integer getPrice();
}
```

### Option 2: Java Record
```java
public record ShoppingCartDto(String owner, String title, Integer price) {}
```

---

## Repository Queries
Use `JOIN` (not `JOIN FETCH`) and alias each selected field to match the projection properties:

```java
@Repository
@Transactional(readOnly = true)
public interface ShoppingCartRepository extends JpaRepository<ShoppingCart, Long> {

    @Query(value = """
        SELECT a.owner AS owner, b.title AS title, b.price AS price 
        FROM ShoppingCart a JOIN a.books b
        """)
    List<ShoppingCartDto> fetchShoppingCart();

    @Query(value = """
        SELECT a.owner AS owner, b.title AS title, b.price AS price
        FROM ShoppingCart a JOIN a.books b WHERE b.price > ?1
        """)
    List<ShoppingCartDto> fetchShoppingCartByPrice(int price);
}
```

---

## Generated SQL

### 1. `fetchShoppingCart()`
```sql
SELECT sc1_0.owner, b1_0.title, b1_0.price 
FROM shopping_cart sc1_0 
JOIN shopping_cart_books b1_0 ON sc1_0.id = b1_0.shopping_cart_id
```

### 2. `fetchShoppingCartByPrice(int price)`
```sql
SELECT sc1_0.owner, b1_0.title, b1_0.price 
FROM shopping_cart sc1_0 
JOIN shopping_cart_books b1_0 ON sc1_0.id = b1_0.shopping_cart_id 
WHERE b1_0.price > ?
```

---

## Best Practices & Caveats
* **Not an Entity Association:** `@ElementCollection` is meant strictly for basic types (`String`, `Integer`, etc.) or `@Embeddable` classes—never for `@Entity` classes.
* **Performance Behavior:** Under the hood, `@ElementCollection` behaves similarly to a unidirectional `@OneToMany` association and carries the same write-time penalties when modified frequently.
