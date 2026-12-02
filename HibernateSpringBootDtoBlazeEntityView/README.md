# Item 34: How to Fetch DTOs via Blaze-Persistence Entity Views

## Overview
**Blaze-Persistence** provides **Entity Views**—interfaces annotated with `@EntityView` that act as strongly-typed, projection-backed DTOs capable of fetching both flat attributes and nested collections efficiently without loading entities into the Persistence Context.

## Defining Simple & Nested Entity Views
```java
@EntityView(Author.class)
public interface AuthorBookView {
    @IdMapping
    Long getId();
    String getName();
    Integer getAge();
    Set<BookView> getBooks();

    @EntityView(Book.class)
    interface BookView {
        @IdMapping
        Long getId();
        String getTitle();
    }
}
```

## Repository Usage
Extend `EntityViewRepository` to query views just like standard Spring Data repositories:
```java
@Repository
@Transactional(readOnly = true)
public interface AuthorBookViewRepository extends EntityViewRepository<AuthorBookView, Long> {}
```
* **Setup Requirements:** Add `blaze-persistence-integration-spring-data` and `blaze-persistence-integration-hibernate` dependencies, and configure `CriteriaBuilderFactory` and `EntityViewManager` beans with `@EnableBlazeRepositories` and `@EnableEntityViews`.
