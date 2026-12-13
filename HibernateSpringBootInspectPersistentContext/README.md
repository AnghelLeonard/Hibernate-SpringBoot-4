# Item 100: How to Inspect the Persistence Context

## What It Means
Hibernate's **Persistence Context** (first-level cache) tracks every managed entity, its loaded snapshot state, and its lazy collections during a transaction. You can unwrap Hibernate's `SessionImplementor` to inspect what is currently in memory and whether Hibernate detects pending dirty changes.

## Key Takeaways
* Unwrap `EntityManager` to `SessionImplementor` and call `session.getPersistenceContext()`.
* Check `getNumberOfManagedEntities()`, `getCollectionEntriesSize()`, and `session.isDirty()` to debug memory usage and dirty checking.
* **Watch out for accidental SQL:** Calling `Arrays.toString(entityEntry.getLoadedState())` calls `.toString()` on uninitialized lazy collections/proxies, which triggers extra `SELECT` queries. Use `Hibernate.isInitialized(...)` to inspect state without loading lazy data.

## Code Examples

### Inspect Managed Entities and Dirty State
```java
SessionImplementor session = entityManager.unwrap(SessionImplementor.class);
org.hibernate.engine.spi.PersistenceContext persistenceContext = session.getPersistenceContext();

System.out.println("Session is open: " + session.isOpen());
System.out.println("Managed entities: " + persistenceContext.getNumberOfManagedEntities());
System.out.println("Collection entries: " + persistenceContext.getCollectionEntriesSize());
System.out.println("Has pending changes (dirty): " + session.isDirty());
```
