# Item 14: How to Clone Entities

## Overview
* Copy-constructors give you explicit control over which fields and associations are copied when duplicating an entity, while preserving a `protected` no-args constructor for Hibernate.

## Cloning Patterns (`@ManyToMany` Example)
1. **Clone Parent & Share Existing Children:**
   * Copy scalar attributes and associate existing children via `books.addAll(author.getBooks())`.
   * *Performance Tip:* Avoid calling bidirectional helper methods (`addBook()`) inside the loop when sharing existing children, as mutating the inverse collection triggers extra `SELECT` queries.
2. **Clone Parent & Deep-Clone Children:**
   * Instantiate new child copies (`new Book(book)`) and synchronize both sides via `addBook()`.

## Unified Copy-Constructor Example
```java
@Entity
public class Author implements Serializable {
    @Id
    private Long id;
    private String name;
    private String genre;
    private int age;

    @ManyToMany
    private Set<Book> books = new HashSet<>();

    protected Author() {}

    public Author(Author author, boolean cloneChildren) {
        this.genre = author.getGenre();
        if (!cloneChildren) {
            books.addAll(author.getBooks());
        } else {
            for (Book book : author.getBooks()) {
                Book bookClone = new Book(book);
                addBook(bookClone);
            }
        }
    }
}
```
