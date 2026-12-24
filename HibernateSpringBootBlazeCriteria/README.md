# Item 133: How to Write Type-Safe Queries via Hibernate's `SelectionSpecification` and `Restriction` APIs

* **Core Idea:** Introduced in Hibernate 7.0, `SelectionSpecification` and `Restriction` provide a clean, type-safe way (using the JPA Metamodel) to add dynamic filters and sorting—even on top of existing HQL/JPQL queries—with much less boilerplate than standard JPA Criteria API.

```java
SelectionSpecification<Book> specification = SelectionSpecification.create(
        Book.class, 
        "from Book where publicationDate > :startDate"
    )
    .restrict(Restriction.like(Book_.title, criteria.titlePattern()))
    .sort(Order.asc(Book_.title));
```
