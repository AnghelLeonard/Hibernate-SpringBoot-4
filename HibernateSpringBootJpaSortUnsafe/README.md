# Item 132: How to Pass Sort Validation

* **Core Idea:** Standard `Sort.by(...)` rejects SQL functions or math formulas because they are not entity fields. `JpaSort.unsafe(...)` bypasses this check so you can sort by calculated expressions—just never pass raw user input into it.

```java
Sort dynamicSort = JpaSort.unsafe(
    Sort.Direction.ASC, 
    "(price * (1 - discountPercentage / 100))"
);
return bookRepository.findAllBooks(dynamicSort);
```
