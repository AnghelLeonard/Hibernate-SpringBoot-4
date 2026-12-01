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

![Figure C-1. Function-based index](images/figure-c-1.png)
*Figure C-1. Function-based index*

---

## 2. The Index Column Order Matters

A database index can span a single column or multiple columns—the latter is known as a **concatenated (or composite) index**. Column order inside a concatenated index has a major impact on whether the optimizer can use it effectively (**the leftmost prefix rule**).

The performance of your SQL statements may be adversely affected if you don’t take into account the fact that the concatenated index column order has a major impact on index usability.

**Figure C-2** depicts the usability of a concatenated index created on two columns (`type, engine`). Notice how the concatenated index column order affects the second query:

```sql
SELECT id, type, engine FROM car WHERE engine = 'V8';
```

![Figure C-2. Concatenated index](images/figure-c-2.png)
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

![Figure C-3. Placing the % wildcard in the LIKE operator](images/figure-c-3.png)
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

![Figure C-4. UNION vs. JOIN](images/figure-c-4.png)
*Figure C-4. UNION vs. JOIN*

---

## Further Reading
- [What is the Difference Between a Join and a Union? — Essential SQL](https://www.essentialsql.com/what-is-the-difference-between-a-join-and-a-union/)
- [10 SQL Tricks That You Didn't Think Were Possible — jOOQ Blog](https://blog.jooq.org/2016/04/25/10-sql-tricks-that-you-didnt-think-were-possible/)

# Appendix D: SQL Phenomena

The SQL phenomena (or anomalies) are:
* Dirty reads
* Non-repeatable reads
* Phantom reads
* Dirty writes
* Read skews
* Write skews
* Lost updates

As their names suggest, these phenomena represent a set of data integrity anomalies that may occur when a developer tries to squeeze performance from transaction concurrency by relaxing the `SERIALIZABLE` isolation level in favor of another transaction isolation level. 

There is always a trade-off between choosing the transaction isolation level and the performance of transaction concurrency.

---

## Dirty Writes

A **dirty write** is a lost update. In a dirty write case, a transaction overwrites another concurrent transaction, which means that both transactions are allowed to affect the same row at the same moment. Figure D-1 depicts a scenario that folds in under the dirty write umbrella.

![Figure D-1. Dirty write](./images/figure-d-1.png)
*Figure D-1. Dirty write*

1. **Step 1:** John tries to pay Mary’s bills. First, his transaction triggers a `SELECT` to query the amount owed. Mary tries to pay these bills at the same time. Therefore, she triggers the exact same query and gets the same result as John ($345).
2. **Step 2:** John’s transaction attempts to pay the entire amount owed. Consequently, the amount to pay is updated to $0.
3. **Step 3:** Mary’s transaction is not aware of this update, and it attempts and succeeds to pay half of the amount owed (her transaction commits). The triggered `UPDATE` sets the amount to pay to $173.
4. **Step 4:** Unfortunately, John’s transaction doesn’t manage to commit and it must be rolled back. Therefore, the amount to pay is restored to $345. This means that Mary has just lost $172.

> **Note:** Making business decisions in such a context is very risky. The good news is that, by default, all database systems prevent dirty writes (even at the `Read Uncommitted` isolation level).

---

## Dirty Reads

A **dirty read** is commonly associated with the `Read Uncommitted` isolation level. In a dirty read case, a transaction reads the uncommitted modifications of another concurrent transaction that rolls back in the end. Figure D-2 depicts a scenario that folds in under the dirty read umbrella.

![Figure D-2. Dirty read](./images/figure-d-2.png)
*Figure D-2. Dirty read*

1. **Step 1:** John tries to pay Mary for her job. His transaction triggers an `UPDATE` that sets the paycheck amount to $5,000.
2. **Step 2:** Later, Mary is using her computer to query her paycheck and notices that John has transferred the money. Mary’s transaction is committed.
3. **Step 3:** Mary decides to go to an ATM to withdraw the money.
4. **Step 4:** Meanwhile, John’s transaction is enriched with more queries.
5. **Step 5:** John’s transaction fails and is rolled back. Therefore, Mary’s paycheck amount is restored to $0.
6. **Step 6:** Finally, Mary reaches the ATM and attempts to withdraw her paycheck. Unfortunately, this is not possible since the ATM reveals a paycheck of $0.

As you can see in Figure D-2, making business decisions based on uncommitted values can be very frustrating and can affect data integrity. As a quick solution, you can simply use a higher isolation level. As a rule of thumb, always check the default isolation level of your database system. Most probably, the default will not be `Read Uncommitted`, but check it anyway since you must be aware of it.

---

## Non-Repeatable Reads

A **non-repeatable read** is commonly associated with the `Read Committed` isolation level. A transaction reads some record while a concurrent transaction writes to the same record (a field or column) and commits. Later, the first transaction reads that same record again and gets a different value (the value that reflects the second transaction’s changes). Figure D-3 depicts a possible scenario in this context.

![Figure D-3. Non-repeatable reads](./images/figure-d-3.png)
*Figure D-3. Non-repeatable reads*

1. **Step 1:** John’s transaction triggers a `SELECT` and fetches the amount of $65,000. At the same time, Mary’s transaction does exactly the same thing.
2. **Step 2:** John’s transaction updates the price from $65,000 to $85,000.
3. **Step 3:** Mary’s transaction reads the price again. The value is still $65,000 (therefore, a dirty read is prevented).
4. **Step 4:** John’s transaction commits.
5. **Step 5:** Mary’s transaction reads the price again. This time, she gets a price of $85,000. The price was updated due to John’s transaction. This is a non-repeatable read.

Non-repeatable reads become problematic when the current transaction (e.g., Mary’s transaction) makes a business decision based on the first read value. One solution is to set the isolation level as `Repeatable Read` or `Serializable` (both of them prevent this anomaly by default). Or, you can keep `Read Committed`, but acquire shared locks via `SELECT FOR SHARE` in an explicit way. Moreover, databases that use **MVCC (Multi-Version Concurrency Control)**, which is most of them, prevent non-repeatable reads by checking the row version to see if it was modified by a transaction that is concurrent to the current one. If it has been modified, the current transaction can be aborted.

Hibernate guarantees session-level repeatable reads (see Item 21). This means that the fetched entities (via direct fetching or entity queries) are cached in the Persistence Context. Subsequent fetches (via direct fetching or entity queries) of the same entities are done from the Persistence Context. Nevertheless, this will not work for conversations that span over several (HTTP) requests. In such cases, a solution will rely on the Extended Persistence Context or, the recommended way, on detached entities (in web applications, the detached entities can be stored in an HTTP session). You also need an application-level concurrency control strategy such as Optimistic Locking to prevent lost updates (see Item 131).

---

## Phantom Reads

A **phantom read** is commonly associated with the `Repeatable Read` isolation level. A transaction reads a range of records (e.g., based on a condition). Meanwhile, a concurrent transaction inserts a new record in the same range of records and commits (e.g., inserts a new record that passes the same condition). Later, the first transaction reads the same range again and it sees the new record. Figure D-4 depicts a possible scenario in this context.

![Figure D-4. Phantom read](./images/figure-d-4.png)
*Figure D-4. Phantom read*

1. **Step 1:** John fetches car prices between $50,000 and $60,000. He gets two records.
2. **Step 2:** Mary inserts a new price of $52,000 (so a new record in the price range used by John). Mary’s transaction commits.
3. **Step 3:** John fetches the prices between $50,000 and $60,000 again. This time, he gets three records, including the one inserted by Mary. This is called a phantom read.

This anomaly can be prevented via the `SERIALIZABLE` isolation level or via MVCC consistent snapshots.

---

## Read Skews

A **read skew** is an anomaly that involves at least two tables (e.g., `car` and `engine`). A transaction reads from the first table (e.g., reads a record from the `car` table). Further, a concurrent transaction updates the two tables in sync (e.g., updates the car fetched by the first transaction and its corresponding engine). After both tables are updated, the first transaction reads from the second table (e.g., reads the engine corresponding to the car fetched earlier). The first transaction sees an older version of the car record (without being aware of the update) and the latest version of the associated engine. Figure D-5 depicts a possible scenario in this context.

![Figure D-5. Read skew](./images/figure-d-5.png)
*Figure D-5. Read skew*

1. **Step 1:** John selects the car called Dacia from the `car` table.
2. **Step 2:** Mary updates in sync the `car` and `engine` tables. Note that Mary’s transaction modified the engine corresponding to the Dacia car from `TCe-D4FT` to `V8`.
3. **Step 3:** John selects the engine corresponding to the Dacia car, and he gets `V8`. This is a read skew.

You can prevent a read skew by acquiring shared locks on every read or by MVCC implementation of the `Repeatable Read` isolation level (or `Serializable`).

---

## Write Skews

A **write skew** is an anomaly that involves at least two tables (e.g., `car` and `engine`). Both tables should be updated in sync, but a write skew allows two concurrent transactions to break this constraint. Let’s clarify this via the scenario shown in Figure D-6.

![Figure D-6. Write skew](./images/figure-d-6.png)
*Figure D-6. Write skew*

1. **Step 1:** John selects the car Dacia and its associated engine, `V8`.
2. **Step 2:** Mary performs the same queries as John and gets the same results (both of them are aware that Dacia and `V8` are not a compatible configuration and either the name of the car or the engine type is wrong).
3. **Step 3:** John decides to update the car name from Dacia to BMW.
4. **Step 4:** Mary decides to update the engine type from `V8` to `TCe-4DFT`. This is a write skew.

You can prevent write skews by acquiring shared locks on every read or by MVCC implementation of the `Repeatable Read` isolation level (or `Serializable`).

---

## Lost Updates

A **lost update** is a popular anomaly that can seriously affect data integrity. A transaction reads a record and uses this information to make business decisions (e.g., decisions that may lead to modification of that record) without being aware that, in the meantime, a concurrent transaction has modified that record and committed. When the first transaction commits, it is totally unaware of the lost update. This causes data integrity issues (e.g., inventory can report a negative quantity). Consider the possible scenario shown in Figure D-7.

![Figure D-7. Lost update](./images/figure-d-7.png)
*Figure D-7. Lost update*

1. **Step 1:** John and Mary fetch the quantity of notebooks (there are five in stock).
2. **Step 2:** Mary decides to buy four notebooks. Therefore, the quantity is reduced from 5 to 1.
3. **Step 3:** John’s transaction is not aware of Mary’s update.
4. **Step 4:** John decides to buy three notebooks. Therefore, the quantity becomes -2 (by definition, the quantity should be a positive integer).

This anomaly affects `Read Committed` isolation level and can be avoided by setting the `Repeatable Read` or `Serializable` isolation level. For the `Repeatable Read` isolation level without MVCC, the database uses shared locks to reject other transactions’ attempts to modify an already fetched record.

In the presence of MVCC, a concurrent transaction (Transaction B) can perform changes to a record already fetched by a previous transaction (Transaction A). When the previous transaction (Transaction A) attempts to commit its change, the database compares the current value of the record version (which was modified by the concurrent transaction commit (Transaction B)) to the version that it is pushed via Transaction A. If there is a mismatch (which means Transaction A has stale data), then Transaction A is rolled back by the application. When a record is modified, Hibernate can automatically attach the record version to the corresponding SQL via the application-level Optimistic Locking mechanism.

With long conversations that span over several (HTTP) requests, besides the application-level Optimistic Locking mechanism, you have to keep the old entity snapshots via Extended Persistence Context or, the recommended way, via detached entities (in web applications, they can be stored in the HTTP session).

# Appendix E: Spring Transaction Isolation Level

Transaction isolation level is directly related to transaction **ACID** properties. As a developer, you can control how the changes to data in a transaction affect concurrent transactions by setting the transaction isolation level to one of its possible values. Moreover, each transaction isolation level closes the gate to a range of phenomena.

This setting can be accomplished via the `@Transactional` annotation's `isolation` element:

```java
@Transactional(isolation = Isolation.READ_UNCOMMITTED)
```

---

## 1. `READ_UNCOMMITTED`

```java
@Transactional(isolation = Isolation.READ_UNCOMMITTED)
```

| Isolation Level | MySQL | PostgreSQL | SQL Server | Oracle |
| :--- | :--- | :--- | :--- | :--- |
| **`READ_UNCOMMITTED`** | Prevents only dirty writes | Not supported | Prevents only dirty writes | Not supported |

The `READ_UNCOMMITTED` isolation level is the most relaxed isolation level. It states that a transaction can read data that is not committed yet. **Figure E-1** depicts a possible scenario in this context (notice the *dirty read* phenomena).

![Figure E-1: Read uncommitted](images/figure-e-1.png)
*Figure E-1. Read uncommitted*

* **Step 1:** John and Mary select the price of the Maserati in their own transactions.
* **Step 2:** John updates the price from `$65,000` to `$85,000`.
* **Step 3:** Mary selects the price again as `$85,000` (this is caused by Read Uncommitted).
* **Step 4:** John commits his transaction, but an error occurs and the transaction rolls back. Therefore, the Maserati’s price is reset to its initial value, `$65,000`.
* **Step 5:** Mary selects the price again as `$65,000`, but she already made some important decisions based on the `$85,000` price that she saw earlier.

---

## 2. `READ_COMMITTED`

```java
@Transactional(isolation = Isolation.READ_COMMITTED)
```

| Isolation Level | MySQL | PostgreSQL | SQL Server | Oracle |
| :--- | :--- | :--- | :--- | :--- |
| **`READ_COMMITTED`** | Prevents only dirty reads and dirty writes | Prevents only dirty reads and dirty writes | Prevents only dirty reads and dirty writes | Prevents only dirty reads and dirty writes |

The `READ_COMMITTED` isolation level states that a transaction cannot read uncommitted data of other concurrent transactions. It’s a common approach to have this isolation level as the default, but note that even if it prevents dirty writes and dirty reads, it still leaves the gate open to many other phenomena. **Figure E-2** depicts a possible scenario in this context (notice the *non-repeatable read* phenomena).

![Figure E-2: Read committed](images/figure-e-2.png)
*Figure E-2. Read committed*

* **Step 1:** John and Mary select the price of the Maserati in their own transactions.
* **Step 2:** John updates the price from `$65,000` to `$85,000`.
* **Step 3:** Mary selects the price again as `$65,000`. Thanks to the `READ_COMMITTED` isolation level, Mary doesn’t see the new price (`$85,000`), since John’s transaction was not committed yet.
* **Step 4:** John successfully commits his transaction and the price becomes `$85,000`.
* **Step 5:** Mary selects the price again as `$85,000` (John’s transaction was committed earlier).

---

## 3. `REPEATABLE_READ`

```java
@Transactional(isolation = Isolation.REPEATABLE_READ)
```

| Isolation Level | MySQL | PostgreSQL | SQL Server | Oracle |
| :--- | :--- | :--- | :--- | :--- |
| **`REPEATABLE_READ`** | Still allows lost updates and write skews | Still allows write skews | Still allows phantom reads | Not supported |

As its name suggests, the `REPEATABLE_READ` isolation level states that a transaction reads the same result across multiple reads. For example, a transaction that reads one record from the database multiple times obtains the same result at each read.

**Figure E-3** depicts a possible scenario in this context (this is specific to MySQL, which doesn’t prevent lost updates but does prevent non-repeatable reads).

![Figure E-3: Repeatable read](images/figure-e-3.png)
*Figure E-3. Repeatable read*

* **Step 1:** John and Mary select the price of the Maserati in their own transactions.
* **Step 2:** John updates the price from `$65,000` to `$85,000` (in MySQL, this is allowed).
* **Step 3:** Mary selects the price again as `$65,000`.
* **Step 4:** John successfully commits his transaction and the price becomes `$85,000`.
* **Step 5:** Mary selects the price again as `$65,000` (MySQL prevents non-repeatable reads).

---

## 4. `SERIALIZABLE`

```java
@Transactional(isolation = Isolation.SERIALIZABLE)
```

| Isolation Level | MySQL | PostgreSQL | SQL Server | Oracle |
| :--- | :--- | :--- | :--- | :--- |
| **`SERIALIZABLE`** | Prevents all phenomena | Prevents all phenomena | Prevents all phenomena (MVCC still allows write skews) | Still allows write skews |

The `SERIALIZABLE` isolation level is very strict, but the trade-off is with performance. It uses locking at all levels, so it’s equivalent to a serial execution. Theoretically speaking, `SERIALIZABLE` should prevent all phenomena, but in practice things are not quite so. The details of implementation are specific to each database and some of them are still prone to several phenomena (see the previous table). **Figure E-4** shows serializable in action.

![Figure E-4: Serializable](images/figure-e-4.png)
*Figure E-4. Serializable*

* **Step 1:** John selects the price of the Maserati in his transaction.
* **Step 2:** Mary attempts to select the same record in her transaction, but John’s transaction has locked this data. So, Mary’s transaction is suspended until the lock is released.
* **Step 3:** John updates the price to `$85,000`.
* **Step 4:** Mary’s transaction is still suspended.
* **Step 5:** John’s transaction is successfully committed and the lock is released.
* **Step 6:** Mary’s transaction is resumed and she reads the price as `$85,000`.
