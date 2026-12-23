# Item 128: How to Use Named (Native) Queries in Spring

* **Core Idea:** Named queries let you keep static JPQL or SQL strings separate from repository methods using `EntityName.methodName` naming. Placing them in `META-INF/jpa-named-queries.properties` is cleaner than annotating entities and allows dynamic `Sort` with named JPQL queries.

```properties
# META-INF/jpa-named-queries.properties
Author.fetchViaSortWhere=SELECT a FROM Author a WHERE a.age > ?1
```

```java
List<Author> fetchViaSortWhere(int age, Sort sort);
```
