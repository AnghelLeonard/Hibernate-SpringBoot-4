# Item 20: How to Use a Static Inner Entity Class

## Overview
* JPA and Hibernate support `@Entity` classes defined as `static` inner classes, provided they have a `protected` or `public` no-args constructor and are scanned by the persistence provider.

## Encapsulating Aggregate Internals (DDD)
* Making a child entity a `protected static` inner class hides it from external packages while allowing the aggregate root to manage invariants and keep a bidirectional `@OneToMany` / `@ManyToOne` mapping for optimal SQL performance.

```java
@Entity
@Table(name = "orders")
public class Order implements Serializable {
    @Id
    private Long id;

    @OneToMany(cascade = CascadeType.ALL, mappedBy = "order", orphanRemoval = true)
    private List<OrderLine> lines = new ArrayList<>();

    public List<OrderLine> getLines() {
        return Collections.unmodifiableList(this.lines);
    }

    public void addBook(String isbn, int quantity, double price) {
        this.lines.add(new OrderLine(this, isbn, quantity, price));
    }

    @Entity
    @Table(name = "order_lines")
    protected static class OrderLine {
        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        private String isbn;
        private int quantity;
        private double price;

        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "order_id")
        private Order order;

        protected OrderLine() {}

        private OrderLine(Order order, String isbn, int quantity, double price) {
            this.order = order;
            this.isbn = isbn;
            this.quantity = quantity;
            this.price = price;
        }
    }
}
```

## Trade-offs & Alternative
* **Pros:** Protects business invariants, requires only one repository (`OrderRepository`), and keeps model packages clean.
* **Cons:** Can reduce reusability and readability as entities grow.
* **Alternative:** Place `public class Order` and package-private `class OrderLine` (no `public` modifier) in separate files within a dedicated package.
