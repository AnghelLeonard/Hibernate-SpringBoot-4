# Item 42: How to Handle Entity Graphs and Basic Attributes

## Overview
By default, Hibernate ignores JPA fetch-graph semantics for `@Basic` scalar fields (such as `age` or `genre`) and loads all basic columns even if they are omitted from `@NamedAttributeNode`.

## Compromise Solution
To restrict which `@Basic` columns are loaded by an Entity Graph:
1. Enable **Hibernate Bytecode Enhancement** (`<enableLazyInitialization>true</enableLazyInitialization>`).
2. Annotate excluded basic fields with `@Basic(fetch = FetchType.LAZY)`:
   ```java
   @Basic(fetch = FetchType.LAZY)
   private String genre;

   @Basic(fetch = FetchType.LAZY)
   private int age;
   ```

## Drawback
Marking basic attributes as `FetchType.LAZY` makes them lazy across **all** queries (including `findById()`), not just queries using the entity graph. Use DTO projections instead if you only want column filtering for specific read-only queries.
