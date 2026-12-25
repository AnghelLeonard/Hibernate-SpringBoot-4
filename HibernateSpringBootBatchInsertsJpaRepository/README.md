# Item 56: How to Batch Inserts in Spring Boot

Batching groups `INSERT`, `UPDATE`, and `DELETE` statements to significantly reduce database and network round trips, improving performance. For example, 1,000 inserts without batching take 1,000 round trips, whereas a batch size of 30 requires only 34 round trips.

---

## Enabling Batching and Preparing the JDBC URL

### Setting the Batch Size

Configure the batch size in `application.properties`:

```properties
spring.jpa.properties.hibernate.jdbc.batch_size=30
```

* **Heavy entities** (e.g., 50 columns, multiple `@Lob` fields, complex parent-child relationships) or non-modern environments: **5 to 30**.
* **Slim entities** (e.g., 3-column lookup tables) in modern environments: **50 to 500** (or **1,000+** for ETL/data migrations).
* **Memory management:** Hibernate holds all managed entities in the Persistence Context regardless of batch size. Periodically call `flush()` and `clear()` during large bulk operations to prevent `OutOfMemoryError` and slow flushes.

> **Note:** Do not confuse `hibernate.jdbc.batch_size` with `hibernate.jdbc.fetch_size`. Avoid `fetch_size` on MySQL and PostgreSQL (which fetch entire result sets in one round trip), though it helps on databases like Oracle (where default fetch size is 10; note that Oracle 26 introduces auto fetch size tuning).

---

## Batching Optimizations

### PostgreSQL & MySQL

Enable statement rewriting so batched inserts are combined into a single multi-value SQL query (`INSERT INTO author (...) VALUES (...), (...), ...`):

**Via `application.properties` (HikariCP):**
```properties
spring.datasource.hikari.data-source-properties.reWriteBatchedInserts=true
```

**Programmatically:**
```java
// PostgreSQL
PGSimpleDataSource ds = ...;
ds.setReWriteBatchedInserts(true);

// MySQL
MysqlDataSource ds = ...;
ds.setRewriteBatchedStatements(true);
```

### Second-Level Cache (L2C) Considerations

Keep L2C disabled if unused (`spring.jpa.properties.hibernate.cache.use_second_level_cache=false`). If active for normal traffic, bypass it during bulk jobs to avoid memory overhead and cache pollution:

```java
// Skip reading from and writing to L2 cache during batch session
session.setCacheMode(CacheMode.IGNORE);
```
*(Use `CacheMode.REFRESH` or invalidate cache regions if updating/deleting existing cached entities.)*

### MySQL-Specific JDBC URL Optimizations

```properties
jdbc:mysql://localhost:3306/bookstoredb?rewriteBatchedStatements=true&useServerPrepStmts=true&cachePrepStmts=true
```

* `rewriteBatchedStatements=true`: Rewrites multiple batched inserts into a single multi-value SQL statement.
* `useServerPrepStmts=true`: Offloads query parsing and optimization to the server (`COM_STMT_PREPARE` / `COM_STMT_EXECUTE`).
* `cachePrepStmts=true`: Enables client-side statement caching (verify compatibility with statement rewriting on older MySQL Connector/J versions).

---

## Preparing Entities for Batching Inserts

Use an assigned identifier instead of `GenerationType.IDENTITY`:

```java
@Entity
public class Author implements Serializable {

    @Id
    private Long id;

    // getters and setters
}
```

> **Why avoid `GenerationType.IDENTITY`?** Hibernate uses transactional write-behind and must know the primary key immediately upon calling `persist()`. Because `IDENTITY` generates keys only upon SQL execution, Hibernate silently disables insert batching. For PostgreSQL, use `GenerationType.SEQUENCE` with an optimized `allocationSize` (avoid sequences on MySQL due to table-emulation overhead, or use **jOOQ** for native identity batching).

---

## Drawbacks of Built-In `saveAll(Iterable<S> entities)`

1. **No `flush()`/`clear()` control:** Accumulates all entities in the Persistence Context until transaction commit, risking memory exhaustion and long-running transactions.
2. **Triggers `merge()` instead of `persist()`:** For assigned IDs without `@Version` (or `Persistable`), `saveAll()` executes extra `SELECT` statements before every `INSERT` to check existence.
3. **Allocates unnecessary `List<S>` instances:** Generates temporary lists of persisted entities on every call, increasing Garbage Collector pressure.

---

## Custom Implementation (`saveInBatch`)

### 1. Define the `BatchRepository` Contract

```java
@NoRepositoryBean
public interface BatchRepository<T, ID extends Serializable> extends JpaRepository<T, ID> {
    <S extends T> void saveInBatch(Iterable<S> entities);
}
```

### 2. Implement `BatchRepositoryImpl`

Use `Propagation.NEVER` to prevent Spring from opening a single long-running transaction:

```java
@Transactional(propagation = Propagation.NEVER)
public class BatchRepositoryImpl<T, ID extends Serializable>
        extends SimpleJpaRepository<T, ID> implements BatchRepository<T, ID> {

    // constructors...

    @Override
    public <S extends T> void saveInBatch(Iterable<S> entities) {
        BatchExecutor batchExecutor = SpringContext.getBean(BatchExecutor.class);
        batchExecutor.saveInBatch(entities);
    }
}
```

### 3. Implement `BatchExecutor`

Commits transactions and clears the `EntityManager` after each batch:

```java
@Component
public class BatchExecutor<T> {

    private static final Logger logger = Logger.getLogger(BatchExecutor.class.getName());

    @Value("${spring.jpa.properties.hibernate.jdbc.batch_size}")
    private int batchSize;

    private final EntityManagerFactory entityManagerFactory;

    public BatchExecutor(EntityManagerFactory entityManagerFactory) {
        this.entityManagerFactory = entityManagerFactory;
    }

    public <S extends T> void saveInBatch(Iterable<S> entities) {
        EntityManager entityManager = entityManagerFactory.createEntityManager();
        EntityTransaction entityTransaction = entityManager.getTransaction();

        try {
            entityTransaction.begin();

            int i = 0;
            for (S entity : entities) {
                if (i % batchSize == 0 && i > 0) {
                    logger.log(Level.INFO, "Flushing the EntityManager containing {0} entities ...", batchSize);
                    entityTransaction.commit();
                    entityTransaction.begin();
                    entityManager.clear();
                }

                entityManager.persist(entity);
                i++;
            }

            logger.log(Level.INFO, "Flushing the remaining entities ...");
            entityTransaction.commit();
        } catch (RuntimeException e) {
            if (entityTransaction.isActive()) {
                entityTransaction.rollback();
            }
            throw e;
        } finally {
            entityManager.close();
        }
    }
}
```

### 4. Register the Custom Base Repository

```java
@SpringBootApplication
@EnableJpaRepositories(repositoryBaseClass = BatchRepositoryImpl.class)
public class MainApplication {
    // ...
}
```

### 5. Usage Example

```java
@Repository
public interface AuthorRepository extends BatchRepository<Author, Long> {}
```

```java
public void batchAuthors() {
    List<Author> authors = new ArrayList<>();
    for (int i = 0; i < 1000; i++) {
        Author author = new Author();
        author.setId((long) i + 1);
        author.setName("Name_" + i);
        author.setGenre("Genre_" + i);
        author.setAge(18 + i);
        authors.add(author);
    }

    authorRepository.saveInBatch(authors);
}
```

> **Verification Tip:** Always verify that batching is actually active using tools like **DataSource-Proxy**, as misconfigurations can cause Hibernate to silently fall back to single-statement execution.

---
<sub>*Brief summary generated by AI based on Spring Boot Persistence Best Practices, Second Edition.*</sub>