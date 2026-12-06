# Item 90: Use SQL Functions with Multiple Parameters in JPQL Queries

## Goal
Call native database functions (like PostgreSQL `width_bucket()` or custom functions) inside JPQL/HQL queries without causing type-check errors.

---

## The Problem
Hibernate checks query types before running SQL. If you use an unknown function inside math (`*`, `+`) or comparisons (`>`, `=`), Hibernate throws a `SemanticException` because it thinks the return type is `Object`.

```sql
-- Fails with SemanticException!
SELECT b.title, b.price * width_bucket(b.price, 20, 65, 3) 
FROM Book b
```

---

## Solution 1: Standard JPQL `cast(function(...))`
Wrap the function in `function()` and `cast()` so Hibernate knows the exact return type. Works in both `SELECT` and `WHERE`.

```sql
-- In SELECT
SELECT b.title, b.price,
       b.price * cast(function('width_bucket', b.price, 20, 65, 3) AS Integer) AS loyaltyPoints
FROM Book b

-- In WHERE
SELECT cast(function('slugify', b.title) AS String) 
FROM Book b 
WHERE cast(function('apply_discount', b.price, 10) AS Integer) > 25
```

---

## Solution 2: Hibernate Inline Type Hint
Use Hibernate's shorter syntax `function('name' AS Type, ...)` instead of `cast()`.

```sql
SELECT b.title, b.price,  
       b.price * function('width_bucket' AS Integer, b.price, 20, 65, 3) AS loyaltyPoints
FROM Book b
```

---

## Solution 3: Register Functions Globally (`FunctionContributor`)
If you use a function often, register it once via `FunctionContributor`. Then you can call it directly like a built-in function.

```java
public class CustomFunctionContributor implements FunctionContributor {
    @Override
    public void contributeFunctions(FunctionContributions fc) {
        TypeConfiguration tc = fc.getTypeConfiguration();
        BasicType<Integer> intType = tc.getBasicTypeRegistry().resolve(StandardBasicTypes.INTEGER);

        // Register fixed-argument function
        fc.getFunctionRegistry().registerPattern(
            "width_bucket",
            "width_bucket(?1, ?2, ?3, ?4)",
            intType
        );
    }
}
```

**Clean JPQL query after registration:**
```sql
SELECT b.title, b.price,
       b.price * width_bucket(b.price, 20, 65, 3) AS loyaltyPoints
FROM Book b
```
