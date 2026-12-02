# Item 39: How to Write `JOIN` Statements

## Overview
Combining explicit SQL/JPQL `JOIN` statements with DTO projections is the cleanest way to fetch read-only data across multiple tables while avoiding `LazyInitializationException`.

## Common Join Patterns in JPQL / HQL
* **`INNER JOIN`:** Returns matching rows from both tables (`FROM Author a INNER JOIN a.books b`).
* **`LEFT` / `RIGHT` / `FULL OUTER JOIN`:** Preserves unmatched rows from one or both sides, filling missing columns with `NULL`. (For MySQL `FULL JOIN`, simulate using `UNION` of `LEFT JOIN` and `RIGHT JOIN`.)
* **Anti-Joins:** Find unmatched records using `LEFT JOIN ... WHERE b.id IS NULL` or `WHERE NOT EXISTS (...)`.
* **`CROSS JOIN`:** Cartesian product of two unrelated entities (`FROM Book b, Format f`).
* **Implicit Joins:** Dot navigation (`b.author.name`) automatically generates an `INNER JOIN` (filtering out rows where `author` is `NULL`). For collections in HQL, use `element(a.books).title` (Hibernate-specific).
* **Lateral Joins (Hibernate-specific):** Correlated subquery in the `FROM` clause ideal for per-group Top-N queries:
  ```sql
  SELECT t.title AS title, t.price AS price, a.name AS name
  FROM Author a INNER JOIN LATERAL (
      SELECT b.title AS title, b.price AS price
      FROM Book b WHERE a.id = b.author.id
      ORDER BY b.price DESC LIMIT 3
  ) AS t ORDER BY a.name
  ```
* **Semi-Joins & Anti-Joins (`EXISTS` / `NOT EXISTS`):** Use `WHERE EXISTS (...)` instead of `JOIN` when checking existence without selecting child columns. Prefer `NOT EXISTS` over `NOT IN` to avoid `NULL` three-valued logic traps.
