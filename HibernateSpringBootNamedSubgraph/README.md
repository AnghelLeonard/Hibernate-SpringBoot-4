# Item 41: How to Fetch Associations via Entity Sub-Graphs

## Overview
**Entity Sub-Graphs** allow you to eagerly fetch multi-level association chains (e.g., `Author` -> `Book` -> `Publisher`) in a single `SELECT` query.

## Ad Hoc Sub-Graph via Dot Notation (`.`)
Keep entities clean by chaining association paths directly in the repository:
```java
@Repository
@Transactional(readOnly = true)
public interface AuthorRepository extends JpaRepository<Author, Long> {
    @Override
    @EntityGraph(attributePaths = {"books.publisher"}, type = EntityGraph.EntityGraphType.FETCH)
    List<Author> findAll();
}
```

## Named Sub-Graph (`@NamedSubgraph`)
```java
@Entity
@NamedEntityGraph(
    name = "author-books-publisher-graph",
    attributeNodes = @NamedAttributeNode(value = "books", subgraph = "publisher-subgraph"),
    subgraphs = @NamedSubgraph(
        name = "publisher-subgraph",
        attributeNodes = @NamedAttributeNode("publisher")
    )
)
public class Author implements Serializable { ... }
```
*(Caution: Avoid deep or wide multi-collection graphs that generate massive Cartesian products.)*
