# Item 126: How to Check if a Transient Entity Exists in the Database via Spring Query By Example (QBE)

* **Core Idea:** Instead of loading an entire entity just to see if it exists, pass a sample entity (probe) into `Example.of(...)` and call `exists()`. By default, QBE ignores `null` fields and joins non-null fields with `AND`, though you can customize matching rules with `ExampleMatcher`.

```java
public boolean existsBook(Book book) {
    Example<Book> bookExample = Example.of(book,
        ExampleMatcher.matchingAll().withIgnorePaths("genre", "price"));
    return bookRepository.exists(bookExample);
}
```
