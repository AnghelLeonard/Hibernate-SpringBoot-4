# Item 21: How to Use Direct Fetching

## Overview
**Direct fetching** (fetching by primary key) is the preferred approach when an entity's ID is known and its lazy associations will not be navigated in the current Persistence Context.

## Lookup Order
When calling `findById()`, `EntityManager.find()`, or `Session.find()`, Hibernate searches strictly in this order:
1. **Current Persistence Context** (First-Level Cache)
2. **Second-Level Cache** (if configured)
3. **Database** (`SELECT` query)

## Session-Level Repeatable Reads
* **Direct Fetching (`findById()` / `find()`):** Returns the cached managed entity from the Persistence Context without issuing a database query.
* **Explicit Entity Queries (JPQL / Native SQL):** Executes a `SELECT` against the database, ignores the returned snapshot if the entity ID is already in the Persistence Context, and returns the existing managed instance to preserve object identity.
* **Scalar / DTO Projections:** Bypass the First-Level Cache completely and always return the latest committed database state (under `READ_COMMITTED`).
* **Forcing a Reload:** Use `EntityManager.refresh(entity)` to overwrite the Persistence Context state with the latest database values.

## Fetching Multiple Entities by ID
* **Spring Data:** `findAllById(Iterable<ID>)` generates a single `WHERE id IN (...)` query.
* **Hibernate 7.2+ API:** `Session.findMultiple(Class<E>, List<?>, FindOption...)` supports batching (`@BatchSize`) and optional Persistence Context inspection (`SessionCheckMode.ENABLED`).

## Example
```java
@Transactional(readOnly = true)
public void directFetching() {
    // Hits the database once and caches in Persistence Context
    Optional<Author> resultSD = authorRepository.findById(1L);

    // Served directly from Persistence Context (0 extra SELECTs)
    Author resultEM = entityManager.find(Author.class, 1L);
}
```
