# Item 131: How to "Rewrite" a Query

* **Core Idea:** Spring Data's `QueryRewriter` lets you modify a SQL or JPQL string right before execution—useful for injecting database-specific hints or toggling MySQL Full-Text Search modes (`IN NATURAL LANGUAGE MODE` vs. `IN BOOLEAN MODE`) cleanly.

```java
@NativeQuery(value = """
    SELECT * FROM book WHERE MATCH(title, content) AGAINST(:keyword _SEARCH_MODE_) 
    ORDER BY MATCH(title, content) AGAINST(:keyword _SEARCH_MODE_) ASC
    """,
    queryRewriter = FullTextQueryRewriter.class)
List<Book> fetchViaFTS(@Param("keyword") String keyword);
```
