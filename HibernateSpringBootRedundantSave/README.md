# Item 115: How to Avoid Redundant `save()` Calls

* **Core Idea:** When you load an entity inside a `@Transactional` method, Hibernate automatically tracks changes (Dirty Checking) and runs the `UPDATE` at flush time. Calling `save()` on an already managed entity wastes CPU and memory by firing unnecessary merge checks.
* **When to use JPQL:** For simple field updates, a bulk `@Modifying` query avoids fetching the entity first.

```java
@Transactional
public void updateAuthorRecommended() {
    Author author = authorRepository.findById(1L).orElseThrow();
    author.setAge(44);
}
```
