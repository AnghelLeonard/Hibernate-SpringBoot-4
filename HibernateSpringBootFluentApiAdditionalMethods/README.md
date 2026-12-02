# Item 11: How to Adopt a Fluent API Style in Entities

## Overview
* Returning `this` instead of `void` from entity setters and bidirectional helper methods (`addBook()`, `removeBook()`) enables clean, chainable object construction.

## Example
```java
@Entity
public class Author implements Serializable {
    @Id
    private Long id;
    private String name;
    private String genre;
    private int age;

    @OneToMany(cascade = CascadeType.ALL, mappedBy = "author", orphanRemoval = true)
    private List<Book> books = new ArrayList<>();

    public Author addBook(Book book) {
        this.books.add(book);
        book.setAuthor(this);
        return this;
    }

    public Author setName(String name) {
        this.name = name;
        return this;
    }
    // Other setters also return 'this'
}

// Usage
Author author = new Author()
    .setName("Joana Nimar")
    .setAge(34)
    .setGenre("History")
    .addBook(new Book().setTitle("A History of Ancient Prague").setIsbn("001-JN"));
```

## Caveats
* **Hibernate-Specific:** The JPA specification does not formally guarantee support for non-void setters.
* **JavaBeans Compliance:** Non-void setters break strict JavaBeans conventions, which can cause issues with reflection-based tools (e.g., Spring `BeanUtils`, certain mappers, or older Jackson modules).
* **Alternative:** Keep standard `void` setters and add separate fluent builder/with methods (e.g., `withName(...)`).
