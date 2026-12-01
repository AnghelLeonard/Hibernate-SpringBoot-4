# Appendix A: (Hibernate) JPA Fundamentals

## What Is a Persistence Unit?

Think of a **persistence unit** as a box holding all the needed information to create an `EntityManagerFactory` instance (see Figure A-1).

![Figure A-1. Persistence unit](./images/figure-a-1.png)
*Figure A-1. Persistence unit*

Among this information are details about the data source (JDBC URL, user, password, SQL dialect, etc.), the list of entities that will be managed, and other specific properties. The persistence unit transaction type can be **resource-local** (single data source) or **JTA** (multiple data sources):

* **Jakarta EE:** You can specify all these details in an XML file named `persistence.xml`.
* **Spring Boot:** You can configure them via `application.properties` (or `application.yml`), and Spring Boot will handle the creation of the persistence unit on your behalf.
* **Programmatic Bootstrapping:** Implementing `jakarta.persistence.spi.PersistenceUnitInfo` provides an alternative for bootstrapping JPA programmatically in both Jakarta EE and Spring.

You identify a persistence unit by a name of your choice. Within the same application, you can define multiple persistence units—each identified by its own name—allowing you to connect to different databases simultaneously.

---

## What Is an EntityManagerFactory?

An `EntityManagerFactory` is a heavy, **thread-safe** object responsible for creating `EntityManager` instances on demand. Because initializing it is expensive—requiring metadata scanning, SQL generation, and connection pool setup—you should instantiate only **one** `EntityManagerFactory` per persistence unit for the entire lifespan of your application.

Using the configuration defined in your persistence unit, the factory exposes the `createEntityManager()` method, which returns a new, lightweight, **application-managed** `EntityManager` on each call.

* **Instantiation:** In standalone Java, you bootstrap it via `Persistence.createEntityManagerFactory("unitName")`. In Jakarta EE or Spring, it is typically managed by the container and injected via `@PersistenceUnit` (though Spring usually abstracts this away in favor of container-managed `@PersistenceContext` injection).
* **Lifecycle:** You can check if a factory is active using `isOpen()` and release its underlying resources (like connection pools and caches) at application shutdown via `close()`. Closing an `EntityManagerFactory` automatically closes all `EntityManager` instances created by it.

---

## What Is an EntityManager?

An `EntityManager` is the primary JPA interface you use to interact with the database—allowing you to persist, read, update, and remove entity instances. Unlike `EntityManagerFactory`, an `EntityManager` is lightweight, **not thread-safe**, and designed to be short-lived (typically scoped to a single transaction or request).

To understand how it works, look at what happens when data is fetched from the database:

* **Reading and Hydration:** When you query data, the database returns a temporary JDBC `ResultSet`. Hibernate immediately reads this stream and transforms the raw column values into a hydrated state (`Object[]` array), which serves as a clean "data snapshot" for tracking changes later (dirty checking).
* **The Persistence Context (First-Level Cache):** Hibernate populates a Java entity object from that hydrated state and stores both the entity and its snapshot inside a dedicated memory zone called the **Persistence Context** (also known as the **First-Level Cache**). See Figure A-2.

![Figure A-2. Persistence Context](./images/figure-a-2.png)
*Figure A-2. Persistence Context*

* **Managing State:** Once inside the Persistence Context, the Java object becomes a **managed entity**. The `EntityManager` acts as your gateway to this cache—tracking any modifications you make to those Java objects in memory and automatically synchronizing them back to the database when the transaction flushes or commits.

> **Note:** Planning to modify the fetched entity objects is a way to exploit the fact that, besides being a cache for entities, the Persistence Context acts as an **entity state transitions buffer** and as a **transactional write-behind cache** as well. At flush time, Hibernate is responsible for translating the buffered entities' state transitions into Data Manipulation Language (DML) statements that are meant to optimally synchronize the in-memory persistent state with the database.

### Transaction Scoping & Flushing

* One single active Persistence Context should be allocated to the currently active database transaction. During the current database transaction lifespan, you can manipulate entities via the `EntityManager` methods (verbs/actions) and Hibernate JPA will buffer the entities’ state transitions. Actions—such as finding objects, persisting or merging them, and removing them from the database—are specific to the `EntityManager`. In a more simplistic day-to-day chat, there is nothing wrong with saying that the `EntityManager` instance is the current Persistence Context. Typically, a single Persistence Context is associated with a transaction, and most applications should maintain a one-to-one relationship between transactions and Persistence Contexts. See Figure A-3.

![Figure A-3. Persistence Context operations](./images/figure-a-3.png)
*Figure A-3. Persistence Context operations*

* After modifying managed entities via operations such as `persist()`, `merge()`, `remove()`, or ordinary state changes detected through dirty checking, Hibernate records these changes within the Persistence Context. In order for these changes to be propagated to the database, the Persistence Context must be flushed. **Flushing** is the process of synchronizing the current Persistence Context with the underlying database by executing the necessary SQL `INSERT`, `UPDATE`, and `DELETE` statements. A flush may occur automatically or be triggered explicitly via `EntityManager.flush()`. Multiple flushes can occur during the lifetime of a single transaction.
  * **`AUTO` (Default):** Flushes before transaction commit and before query execution when required to maintain query consistency.
  * **`COMMIT`:** Normally defers synchronization until transaction commit.

  Conceptually, a flush can be viewed as the execution of the DML statements necessary to propagate the in-memory entity state transitions to the database. See Figure A-4.

![Figure A-4. Persistence Context flush time](./images/figure-a-4.png)
*Figure A-4. Persistence Context flush time*

### Detaching & Merging (Hibernate 7)

* Once a transaction-scoped Persistence Context ends—typically when the current transaction commits or rolls back—all entities that were managed by that Persistence Context become **detached**. Entities can also be detached explicitly by calling `EntityManager.detach()` for a specific entity, `EntityManager.clear()` for all managed entities, or implicitly when the `EntityManager` is closed. Detached entities are no longer tracked by Hibernate, so subsequent state changes are not automatically synchronized with the database. To propagate later modifications, the detached state must be associated with a new Persistence Context, most commonly via the JPA `merge()` operation, which copies the detached state into a managed entity instance. This behavior is characteristic of a transaction-scoped Persistence Context, which is the default model used by Spring Data JPA. JPA also defines an **Extended Persistence Context**, whose lifetime can span multiple transactions and in which entities may remain managed after individual transactions complete.

> **Hibernate 7 Update:** Hibernate 7 removed the legacy `Session.update()` and `Session.saveOrUpdate()` methods and promotes the standard JPA `merge()` operation for detached entities. Unlike the old reattachment mechanism, `merge()` copies the detached entity state onto a managed entity instance. Hibernate first checks the Persistence Context and reuses an existing managed instance when available; otherwise it loads one. Because the resulting entity is managed and participates in normal dirty checking, Hibernate issues an `UPDATE` only when it detects state changes. Furthermore, `merge()` supports cascading through associations configured with `CascadeType.MERGE`, making it the preferred mechanism for detached entity graphs.

* Upon detaching, objects leave the Persistence Context and continue to live outside of it. This means that JPA will not manage them anymore—they don’t get special treatment and are just usual Java objects. For example, calling `EntityManager#remove(detached_entity)` will throw an `IllegalArgumentException`. See Figure A-5.

![Figure A-5. Persistence Context with detached entities](./images/figure-a-5.png)
*Figure A-5. Persistence Context with detached entities*

Programmatically, you can open an `EntityManager` via injection (`@PersistenceContext`) or via `EntityManagerFactory#createEntityManager()`. You can check the status of an `EntityManager` via the `isOpen()` method, you can clear it via the `clear()` method, and you can close it via the `close()` method.

---

## Entity State Transitions

A JPA entity can be in any of the following four lifecycle states:

* **Transient (or New):** A newly instantiated Java object that is not associated with any Persistence Context and has no representation in the database. Hibernate does not track it or issue any SQL for it until you explicitly persist or merge it.
* **Managed (or Persistent):** The entity is currently tracked inside an active Persistence Context (either loaded from the database or newly scheduled via `persist()` / `merge()`). In read-write mode, Hibernate runs its Dirty Checking mechanism at flush time and automatically issues `INSERT` or `UPDATE` statements to synchronize any state changes with the database.
* **Detached:** The entity was previously managed, but its Persistence Context was closed or cleared (`clear()`), or the entity was explicitly detached (`detach()` / `evict()`). It still represents a database row, but Hibernate no longer tracks it—any modifications made to a detached entity are ignored unless you merge it back into a Persistence Context.
* **Removed:** A previously managed entity that has been marked for deletion via `remove()`. It remains in the Persistence Context until flush time, when Hibernate issues the corresponding `DELETE` statement to remove the row from the database.

### Summary of SQL Generation

* An entity that passes from **transient** to **managed** is translated into an `INSERT` statement.
* An entity that passes from **managed** to **removed** is translated into an `DELETE` statement.
* An entity that is **managed** and **modified** is handled by Dirty Checking to issue an `UPDATE` statement.

Figures A-6 and A-7 represent the entity state transitions in Hibernate JPA and Hibernate 7 Core ORM:

![Figure A-6. Hibernate JPA entity state transitions and Spring Data built-in counterparts](./images/figure-a-6.png)
*Figure A-6. Hibernate JPA entity state transitions and Spring Data built-in counterparts*

![Figure A-7. Hibernate 7 ORM entity state transitions](./images/figure-a-7.png)
*Figure A-7. Hibernate 7 ORM entity state transitions*

# APPENDIX B (Associations Efficiency)

The first chapter of this book covered the best practices for writing efficient associations. As a quick guide, try to follow these rules:

### One-to-One
* Unidirectional/bidirectional `@OneToOne` with `@MapsId` and bidirectional `@OneToOne` with `@MapsId` on child and `optional=false` on parent is efficient
* Bidirectional `@OneToOne` without `@MapsId` and Bytecode Enhancement and bidirectional `@OneToOne` with Bytecode Enhancement and `optional=true` is less efficient

### One-to-Many
* Bidirectional `@OneToMany` and unidirectional `@ManyToOne` are efficient
* Bidirectional `@OneToMany` with `@JoinColumn(name = "foo_id", insertable = false, updatable = false)`, unidirectional `@OneToMany` with `Set`, `@JoinColumn` and/or `@OrderColumn` are less efficient
* Unidirectional `@OneToMany` with `List` is quite inefficient

### Many-to-Many
* Unidirectional/bidirectional `@ManyToMany` with `Set` and the alternative (relying on two bidirectional `@OneToMany` associations) are efficient
* Unidirectional/bidirectional `@ManyToMany` with `@OrderColumn` is less efficient
* Unidirectional/bidirectional `@ManyToMany` with `List` is quite inefficient

# Appendix C: Five SQL Performance Tips That Will Save Your Day

## 1. Using SQL Functions in the WHERE Clause

It’s well known that database indexes are meant to increase the performance of SQL queries. An index can turn a slow SQL into a fast SQL and influence the choice of the execution plan.

In order to be used by the database, the existence of an index is necessary, **but it is not sufficient**. In other words, an index is used or ignored depending on how you write the SQL.

For example, consider an index on a table column (e.g., `address`) to which you apply a SQL function in the `WHERE` clause. In such a case, **the index will not be used!** The index cannot be used because the database can’t find the corresponding index on `function_name(address)`. The index is only on that column.

One potential solution is to create an index on `function_name(address)`. This is known as a **function-based index** (see **Figure C-1**):

```sql
CREATE INDEX addridx ON address (TRIM(addr));
```

Or, if function-based indexes are not supported by your database engine:

```sql
ALTER TABLE address ADD trim_addr AS TRIM(addr);
CREATE INDEX addridx ON address (trim_addr);
```

![Figure C-1. Function-based index](images/figure-c-1-function-based-index.png)
*Figure C-1. Function-based index*

---

## 2. The Index Column Order Matters

A database index can span a single column or multiple columns—the latter is known as a **concatenated (or composite) index**. Column order inside a concatenated index has a major impact on whether the optimizer can use it effectively (**the leftmost prefix rule**).

The performance of your SQL statements may be adversely affected if you don’t take into account the fact that the concatenated index column order has a major impact on index usability.

**Figure C-2** depicts the usability of a concatenated index created on two columns (`type, engine`). Notice how the concatenated index column order affects the second query:

```sql
SELECT id, type, engine FROM car WHERE engine = 'V8';
```

![Figure C-2. Concatenated index](images/figure-c-2-concatenated-index.png)
*Figure C-2. Concatenated index*

---

## 3. Primary Key vs. Unique Key

Both primary keys and unique keys enforce uniqueness, but they serve different roles and behave differently across database engines:

| Attribute | Primary Key | Unique Key |
| :--- | :--- | :--- |
| **Purpose** | Serves as the canonical identifier for each row in a table. | Enforces uniqueness on alternate columns (e.g., email address or national ID). |
| **Nullability** | Implicitly enforces `NOT NULL`. | Allows `NULL` values (multiple `NULL`s in PostgreSQL, MySQL, and Oracle; at most one `NULL` by default in SQL Server). |
| **Quantity per Table** | Only **one** primary key per table. | Multiple unique keys can be defined per table. |
| **Index Type** | Creates a **clustered index** by default in SQL Server and MySQL (InnoDB); non-clustered B-tree in PostgreSQL and Oracle. | Creates a **non-clustered index** by default across SQL Server, MySQL (InnoDB), PostgreSQL, and Oracle. |
| **Composite Keys** | Can span single or multiple columns: `PRIMARY KEY (a, b)`. | Can span single or multiple columns: `UNIQUE (a, b)`. |
| **Mutability** | Should be treated as immutable in application design (especially in JPA/Hibernate, where modifying `@Id` is unsupported). | Safer to modify or drop as business rules evolve. |
| **Under the Hood** | Enforced via an underlying unique index + `NOT NULL` constraint. | Enforced automatically by creating an underlying unique index. |

> **Performance Tip:** Commonly, unique indexes come into play when performance is involved. For example, if the database knows that, for a condition of type `WHERE a = ?1`, there will be only one suitable record, it will prepare an optimized execution plan.

---

## 4. LIKE vs. Equals (=)

There is a debate about using the `LIKE` operator versus equals (`=`).

The `LIKE` operator is useful for flexible string matching, whereas equals (`=`) is useful when you don’t need wildcards. The positions of wildcards in `LIKE` expressions can have a significant impact on choosing the execution plan and on the index range that needs to be scanned.

As a rule of thumb, you should **put wildcards as late as possible** in the pattern matching and **try to avoid wildcards on the first position**. Leading wildcards can trigger a full table/index scan and cause a major performance penalty.

Think of `LIKE` performance and `LIKE` vs. equals (`=`) in terms of **SARGability**, not in terms of comparing the operators. `LIKE` operator usage is strongly related to index utilization:
- If there is an index and the search string starts with a wildcard (e.g., `LIKE '%abc'`) or there is no index to sustain SARGable expressions, the query will read every row in the table (**full table scan**). In this case, `LIKE` and `=` will likely perform the same.
- If the `LIKE` operator starts to represent a significant performance penalty, consider **full-text indexing** or full-text search tools (e.g., Hibernate Search, Lucene, Solr), which provide more advanced operators than `LIKE`.

In **Figure C-3**, you can see the usage of `LIKE` to search for a `"maryland"` string:

![Figure C-3. Placing the % wildcard in the LIKE operator](images/figure-c-3-like-wildcard.png)
*Figure C-3. Placing the % wildcard in the LIKE operator*

### Rules of Thumb
- Place wildcards as late as possible and never on the first position.
- Try to provide a "consistent" access predicate.

---

## 5. UNION vs. UNION ALL and JOIN Flavors

### `UNION` vs. `UNION ALL`
- **`UNION` removes duplicate rows** from the combined result set, whereas **`UNION ALL` keeps all rows as-is**.
- Whenever you know the combined records are already unique (or duplicates are acceptable), **use `UNION ALL` instead of `UNION`**.
- `UNION` is typically much slower and uses more CPU and memory because the database must deduplicate the results (via hashing or sorting). However, if there are massive numbers of duplicates and network bandwidth is a bottleneck, deduplicating on the database with `UNION` can occasionally be faster than transferring duplicate rows over the network.
- **Neither `UNION` nor `UNION ALL` guarantees sorted output**—even if a `UNION` plan happens to use a sort for deduplication, modern optimizers often use hash-based deduplication instead. Always add an explicit `ORDER BY` if you need deterministic ordering.

### `UNION (ALL)` vs. `JOIN`
- `UNION (ALL)` and `JOIN` serve fundamentally different purposes: **`UNION (ALL)` stacks rows vertically** from multiple `SELECT` statements, while **`JOIN` combines columns horizontally** across related tables.
- When a query can be written using either approach (for example, replacing complex `OR` conditions with `UNION ALL`), inspect the execution plan (`EXPLAIN`) and benchmark both. Keep in mind that `UNION` (distinct) is a **blocking operator** due to deduplication, whereas `UNION ALL` streams rows directly—and `JOIN` performance depends heavily on whether the optimizer chooses a streaming Nested Loops join or a blocking Hash/Merge join.

A famous and very inspired representation of how `JOIN` and `UNION` work is shown in **Figure C-4** (originally from [Essential SQL](https://www.essentialsql.com/what-is-the-difference-between-a-join-and-a-union/)):

![Figure C-4. UNION vs. JOIN](images/figure-c-4-union-vs-join.png)
*Figure C-4. UNION vs. JOIN*

---

## Further Reading
- [What is the Difference Between a Join and a Union? — Essential SQL](https://www.essentialsql.com/what-is-the-difference-between-a-join-and-a-union/)
- [10 SQL Tricks That You Didn't Think Were Possible — jOOQ Blog](https://blog.jooq.org/2016/04/25/10-sql-tricks-that-you-didnt-think-were-possible/)

