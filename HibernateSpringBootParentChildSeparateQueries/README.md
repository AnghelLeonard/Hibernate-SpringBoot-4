# Item 129: The Best Way to Fetch Parent and Children in Different Queries/Requests

* **Core Idea:** When loading a parent entity first and its child list in a later request, do not re-fetch the parent just to call `Hibernate.initialize()` on its collection (which runs 2 queries). Instead, query the children directly by parent in one `SELECT`.

```java
@Query("SELECT b FROM Book b WHERE b.author = ?1")
List<Book> fetchByAuthor(Author author);
```
