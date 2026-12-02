# Item 19: How to Unproxy a Proxy

## How Hibernate Proxies Work
* `EntityManager#getReference()` / `getReferenceById()` returns a runtime subclass proxy (`Author$HibernateProxy`) with unpopulated fields that lazily triggers a `SELECT` when accessed inside an open Persistence Context (otherwise throwing `LazyInitializationException`).
* Collections are wrapped in `PersistentBag`/`PersistentList`, `PersistentSet`, or `PersistentMap`.
* **Equality:** A loaded entity instance and its proxy are **not** equal (`author.equals(proxy)` is `false`).

## Checking Initialization
* **Associations / Entities:** Use `Hibernate.isInitialized(proxy)` or JPA's `Persistence.getPersistenceUtil().isLoaded(proxy)`.
* **Lazy Scalar Attributes:** Use `Hibernate.isPropertyInitialized(proxy, "fieldName")` (avoid using this for associations, as it can return false positives).

## Unproxying Example
```java
Author proxy = authorRepository.getReferenceById(1L);

// Initializes the proxy (executes SELECT) and returns the underlying entity class
Author unproxiedAuthor = (Author) Hibernate.unproxy(proxy);

// Now equals() against a loaded Author instance returns true
boolean isEqual = loadedAuthor.equals(unproxiedAuthor); // true
```
