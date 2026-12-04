# Item 58: How to Control Batch Size at the Session Level

While `spring.jpa.properties.hibernate.jdbc.batch_size` sets a global batch size across all Hibernate sessions, Hibernate also allows overriding the batch size dynamically per session.

---

## Setting Session-Level Batch Size

Unwrap the Hibernate `Session` from the JPA `EntityManager` and call `Session#setJdbcBatchSize(int)`:

```java
private static final int BATCH_SIZE = 30;
private EntityManager entityManager = ...;

Session session = entityManager.unwrap(Session.class);
session.setJdbcBatchSize(BATCH_SIZE);

int i = 0;
for (S entity : entities) {
    if (i % session.getJdbcBatchSize() == 0 && i > 0) {
        entityManager.flush();
        entityManager.clear();
    }

    entityManager.persist(entity);
    i++;
}
```

### When to Use
* Different bulk jobs in the same application have vastly different entity weights (e.g., slim lookup entities vs. wide entities with `@Lob` columns).
* You need fine-grained control over memory and transaction boundaries for a specific workflow without altering global application defaults.
