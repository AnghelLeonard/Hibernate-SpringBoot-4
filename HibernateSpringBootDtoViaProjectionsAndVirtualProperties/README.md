# Item 27: How to Enrich Spring Projections with Virtual Properties

## Overview
**Open projections** allow you to define projection methods that do not match entity attributes, computing values dynamically at runtime.

## SpEL Expressions (`@Value`) vs. Java `default` Methods
* **`@Value` with SpEL:** Evaluates expressions using Java Reflection for every row, which causes significant performance overhead on large result sets and lacks compile-time type safety.
* **Java `default` Methods (Preferred):** Compiles to native bytecode with zero reflection overhead and full type safety.

## Recommended Pattern
```java
public interface AuthorNameAgeDefaults {
    String getName();
    Integer getAge(); // Exposed for default method calculation

    default String years() {
        return String.valueOf(getAge());
    }

    default int rank() {
        return (int) (Math.random() * 10000);
    }

    default String books() {
        return "5";
    }
}
```
