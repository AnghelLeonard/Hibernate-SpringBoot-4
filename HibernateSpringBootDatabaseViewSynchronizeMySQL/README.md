# Item 122: How to Synchronize a Database View

* **Core Idea:** When a view is stored in the Second-Level Cache (L2) or Query Cache, Hibernate does not know when the underlying table changes, which causes stale reads. Add `@Synchronize` to link the view to its physical table(s) so Hibernate flushes pending changes and invalidates stale cache entries.

```java
@Entity
@Immutable
@Cacheable
@Cache(usage = CacheConcurrencyStrategy.READ_ONLY, region = "customer-order-summary") 
@Synchronize(value = "orders")
public class CustomerOrderSummary implements Serializable { ... }
```
