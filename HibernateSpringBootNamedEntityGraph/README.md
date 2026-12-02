# Item 40: How to Fetch Associations via JPA Entity Graphs

## Overview
**JPA Entity Graphs** define reusable fetch plans decoupled from specific queries, allowing you to override `FetchType.LAZY` at runtime across Query Builder methods, Specifications, and JPQL.

## Fetch Graph vs. Load Graph
* **`EntityGraphType.FETCH` (Default):** Attributes in `attributeNodes` are `EAGER`; all other attributes are treated as `LAZY`.
* **`EntityGraphType.LOAD`:** Attributes in `attributeNodes` are `EAGER`; all other attributes retain their mapped `FetchType`.

## Ways to Define an Entity Graph
1. **Ad Hoc (`@EntityGraph` on Repository):**
   ```java
   @Override
   @EntityGraph(attributePaths = {"books"}, type = EntityGraph.EntityGraphType.FETCH)
   List<Author> findAll();
   ```
2. **Named (`@NamedEntityGraph` on Entity):**
   ```java
   @Entity
   @NamedEntityGraph(name = "author-books-graph", attributeNodes = @NamedAttributeNode("books"))
   public class Author { ... }
   ```
3. **Programmatic (`EntityManager` + JPA Metamodel):**
   ```java
   EntityGraph<Author> graph = entityManager.createEntityGraph(Author.class);
   graph.addAttributeNodes(Author_.books);
   ```

## Important Caveats
* **Owner Required in `SELECT`:** In JPQL queries, the root entity owning the association must be in the `SELECT` clause.
* **`MultipleBagFetchException`:** Fetching multiple `List` collections simultaneously fails; fetch at most one collection per query or use `MULTISET`.
* **No Native Queries & In-Memory Pagination:** Entity graphs do not work with native SQL, and combining them with `Pageable` on collection joins triggers in-memory pagination.
