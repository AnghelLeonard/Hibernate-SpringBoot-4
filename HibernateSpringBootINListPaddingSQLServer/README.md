# Item 124: How to Enhance SQL Statement Caching via `IN` Clause Parameter Padding

* **Core Idea:** Queries with different numbers of `IN` parameters (e.g., `IN (?, ?)` vs. `IN (?, ?, ?)`) generate different SQL strings, filling up Hibernate's Query Plan Cache and the database's execution plan cache. Enabling parameter padding rounds the parameter count up to powers of 2 (2, 4, 8, 16...) by repeating the last value, so fewer SQL shapes are cached.

```properties
spring.jpa.properties.hibernate.query.in_clause_parameter_padding=true
```

```sql
-- 3 parameters padded to 4 bind parameters
SELECT ... FROM author a1_0 WHERE a1_0.id IN (1, 2, 3, 3)
```
