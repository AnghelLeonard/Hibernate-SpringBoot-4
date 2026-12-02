# Item 46: How to Use the `Streamable` Utility

## Overview
`org.springframework.data.util.Streamable` is a Spring Data return type alternative to `Iterable`/`List` that offers fluent `filter()`, `map()`, `flatMap()`, and `and()` methods.

## Performance Pitfalls to Avoid
* **Don't chop columns with `.map()`:** Fetching full entities and calling `.map(Author::getName)` loads all columns from the database. Use a DTO projection instead.
* **Don't filter rows in memory with `.filter()`:** Fetching all rows and calling `.filter(a -> a.getAge() > 40)` wastes I/O and memory. Filter in SQL (`findByGenreAndAgeGreaterThan`).
* **Watch out for `.and()`:** Concatenating two `Streamable` queries executes **two separate `SELECT` statements** and does **not** deduplicate overlapping rows.

## Custom `Streamable` Wrapper Types
You can return a custom domain wrapper class directly from a Spring Data repository if it:
1. Implements `Streamable<T>`
2. Exposes a public constructor or static `of(...)` / `valueOf(...)` factory method accepting `Streamable<T>`.

```java
public class Books implements Streamable<Book> {
    private final Streamable<Book> streamable;

    public Books(Streamable<Book> streamable) {
        this.streamable = streamable;
    }

    public int sumPrices() {
        return streamable.stream().mapToInt(Book::getPrice).sum();
    }

    @Override
    public Iterator<Book> iterator() {
        return streamable.iterator();
    }
}
```
