# Item 36: How to Decide Between `JOIN` and `JOIN FETCH`

## Overview
Both `JOIN` and `JOIN FETCH` join tables in SQL, but they differ critically in whether associated entities are initialized in the `SELECT` clause.

## Behavioral Differences
| Feature | `INNER JOIN` (`SELECT a FROM Author a JOIN a.books b`) | `JOIN FETCH` (`SELECT a FROM Author a JOIN FETCH a.books b`) |
| :--- | :--- | :--- |
| **Selects Child Columns?** | **No** (fetches only `Author` columns) | **Yes** (fetches `Author` + `Book` columns) |
| **Calling `author.getBooks()`** | Fires a **secondary `SELECT`** (N+1 risk) | Already initialized (**0 extra queries**) |
| **Effect of `WHERE b.price > ?1`** | Filters which `Author`s are returned, but `getBooks()` still loads **all** books of those authors | Filters both `Author`s and the initialized `books` collection |

## Rules of Thumb
* **Modifying Entities:** Use **`JOIN FETCH`** so Hibernate loads parent and child entities in 1 query.
* **Read-Only Data:** Use **`JOIN` + DTO projection** to select only needed columns without Persistence Context overhead.
* **Invalid Syntax:** Never use `JOIN FETCH` when the parent owner is omitted from the `SELECT` clause (e.g., `SELECT a.age FROM Author a JOIN FETCH a.books` throws `SemanticException`).
