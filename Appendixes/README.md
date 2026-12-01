# Appendix A: (Hibernate) JPA Fundamentals

## What Is a Persistence Unit?

Think of a **persistence unit** as a box holding all the needed information to create an `EntityManagerFactory` instance (see Figure A-1) [0.1.9].

![Figure A-1. Persistence unit](./images/figure-a-1.png)
*Figure A-1. Persistence unit* [0.1.9]

Among this information are details about the data source (JDBC URL, user, password, SQL dialect, etc.), the list of entities that will be managed, and other specific properties [0.1.9]. The persistence unit transaction type can be **resource-local** (single data source) or **JTA** (multiple data sources) [0.1.9, 0.1.10]:

* **Jakarta EE:** You can specify all these details in an XML file named `persistence.xml` [0.1.10].
* **Spring Boot:** You can configure them via `application.properties` (or `application.yml`), and Spring Boot will handle the creation of the persistence unit on your behalf [0.1.10].
* **Programmatic Bootstrapping:** Implementing `jakarta.persistence.spi.PersistenceUnitInfo` provides an alternative for bootstrapping JPA programmatically in both Jakarta EE and Spring [0.1.10].

You identify a persistence unit by a name of your choice [0.1.10]. Within the same application, you can define multiple persistence units—each identified by its own name—allowing you to connect to different databases simultaneously [0.1.10].

---

## What Is an EntityManagerFactory?

An `EntityManagerFactory` is a heavy, **thread-safe** object responsible for creating `EntityManager` instances on demand [0.1.10]. Because initializing it is expensive—requiring metadata scanning, SQL generation, and connection pool setup—you should instantiate only **one** `EntityManagerFactory` per persistence unit for the entire lifespan of your application [0.1.10].

Using the configuration defined in your persistence unit, the factory exposes the `createEntityManager()` method, which returns a new, lightweight, **application-managed** `EntityManager` on each call [0.1.10].

* **Instantiation:** In standalone Java, you bootstrap it via `Persistence.createEntityManagerFactory("unitName")` [0.1.10]. In Jakarta EE or Spring, it is typically managed by the container and injected via `@PersistenceUnit` (though Spring usually abstracts this away in favor of container-managed `@PersistenceContext` injection) [0.1.10].
* **Lifecycle:** You can check if a factory is active using `isOpen()` and release its underlying resources (like connection pools and caches) at application shutdown via `close()` [0.1.10]. Closing an `EntityManagerFactory` automatically closes all `EntityManager` instances created by it [0.1.10].

---

## What Is an EntityManager?

An `EntityManager` is the primary JPA interface you use to interact with the database—allowing you to persist, read, update, and remove entity instances [0.1.11]. Unlike `EntityManagerFactory`, an `EntityManager` is lightweight, **not thread-safe**, and designed to be short-lived (typically scoped to a single transaction or request) [0.1.11].

To understand how it works, look at what happens when data is fetched from the database [0.1.11]:

* **Reading and Hydration:** When you query data, the database returns a temporary JDBC `ResultSet` [0.1.11]. Hibernate immediately reads this stream and transforms the raw column values into a hydrated state (`Object[]` array), which serves as a clean "data snapshot" for tracking changes later (dirty checking) [0.1.11].
* **The Persistence Context (First-Level Cache):** Hibernate populates a Java entity object from that hydrated state and stores both the entity and its snapshot inside a dedicated memory zone called the **Persistence Context** (also known as the **First-Level Cache**) [0.1.11]. See Figure A-2 [0.1.11].

![Figure A-2. Persistence Context](./images/figure-a-2.png)
*Figure A-2. Persistence Context* [0.1.11]

* **Managing State:** Once inside the Persistence Context, the Java object becomes a **managed entity** [0.1.12]. The `EntityManager` acts as your gateway to this cache—tracking any modifications you make to those Java objects in memory and automatically synchronizing them back to the database when the transaction flushes or commits [0.1.12].

> **Note:** Planning to modify the fetched entity objects is a way to exploit the fact that, besides being a cache for entities, the Persistence Context acts as an **entity state transitions buffer** and as a **transactional write-behind cache** as well [0.1.12]. At flush time, Hibernate is responsible for translating the buffered entities' state transitions into Data Manipulation Language (DML) statements that are meant to optimally synchronize the in-memory persistent state with the database [0.1.12].

### Transaction Scoping & Flushing

* One single active Persistence Context should be allocated to the currently active database transaction [0.1.12]. During the current database transaction lifespan, you can manipulate entities via the `EntityManager` methods (verbs/actions) and Hibernate JPA will buffer the entities’ state transitions [0.1.12]. Actions—such as finding objects, persisting or merging them, and removing them from the database—are specific to the `EntityManager` [0.1.12]. In a more simplistic day-to-day chat, there is nothing wrong with saying that the `EntityManager` instance is the current Persistence Context [0.1.12]. Typically, a single Persistence Context is associated with a transaction, and most applications should maintain a one-to-one relationship between transactions and Persistence Contexts [0.1.12]. See Figure A-3 [0.1.12].

![Figure A-3. Persistence Context operations](./images/figure-a-3.png)
*Figure A-3. Persistence Context operations* [0.1.13]

* After modifying managed entities via operations such as `persist()`, `merge()`, `remove()`, or ordinary state changes detected through dirty checking, Hibernate records these changes within the Persistence Context [0.1.13]. In order for these changes to be propagated to the database, the Persistence Context must be flushed [0.1.13]. **Flushing** is the process of synchronizing the current Persistence Context with the underlying database by executing the necessary SQL `INSERT`, `UPDATE`, and `DELETE` statements [0.1.13]. A flush may occur automatically or be triggered explicitly via `EntityManager.flush()` [0.1.13]. Multiple flushes can occur during the lifetime of a single transaction [0.1.13].
  * **`AUTO` (Default):** Flushes before transaction commit and before query execution when required to maintain query consistency [0.1.13].
  * **`COMMIT`:** Normally defers synchronization until transaction commit [0.1.13].
  
  Conceptually, a flush can be viewed as the execution of the DML statements necessary to propagate the in-memory entity state transitions to the database [0.1.13]. See Figure A-4 [0.1.13].

![Figure A-4. Persistence Context flush time](./images/figure-a-4.png)
*Figure A-4. Persistence Context flush time* [0.1.14]

### Detaching & Merging (Hibernate 7)

* Once a transaction-scoped Persistence Context ends—typically when the current transaction commits or rolls back—all entities that were managed by that Persistence Context become **detached** [0.1.14]. Entities can also be detached explicitly by calling `EntityManager.detach()` for a specific entity, `EntityManager.clear()` for all managed entities, or implicitly when the `EntityManager` is closed [0.1.14]. Detached entities are no longer tracked by Hibernate, so subsequent state changes are not automatically synchronized with the database [0.1.14]. To propagate later modifications, the detached state must be associated with a new Persistence Context, most commonly via the JPA `merge()` operation, which copies the detached state into a managed entity instance [0.1.14]. This behavior is characteristic of a transaction-scoped Persistence Context, which is the default model used by Spring Data JPA [0.1.14]. JPA also defines an **Extended Persistence Context**, whose lifetime can span multiple transactions and in which entities may remain managed after individual transactions complete [0.1.14].

> **Hibernate 7 Update:** Hibernate 7 removed the legacy `Session.update()` and `Session.saveOrUpdate()` methods and promotes the standard JPA `merge()` operation for detached entities [0.1.15]. Unlike the old reattachment mechanism, `merge()` copies the detached entity state onto a managed entity instance [0.1.15]. Hibernate first checks the Persistence Context and reuses an existing managed instance when available; otherwise it loads one [0.1.15]. Because the resulting entity is managed and participates in normal dirty checking, Hibernate issues an `UPDATE` only when it detects state changes [0.1.15]. Furthermore, `merge()` supports cascading through associations configured with `CascadeType.MERGE`, making it the preferred mechanism for detached entity graphs [0.1.15].

* Upon detaching, objects leave the Persistence Context and continue to live outside of it [0.1.15]. This means that JPA will not manage them anymore—they don’t get special treatment and are just usual Java objects [0.1.15]. For example, calling `EntityManager#remove(detached_entity)` will throw an `IllegalArgumentException` [0.1.15]. See Figure A-5 [0.1.15].

![Figure A-5. Persistence Context with detached entities](./images/figure-a-5.png)
*Figure A-5. Persistence Context with detached entities* [0.1.15]

Programmatically, you can open an `EntityManager` via injection (`@PersistenceContext`) or via `EntityManagerFactory#createEntityManager()` [0.1.15]. You can check the status of an `EntityManager` via the `isOpen()` method, you can clear it via the `clear()` method, and you can close it via the `close()` method [0.1.15, 0.1.16].

---

## Entity State Transitions

A JPA entity can be in any of the following four lifecycle states [0.1.16]:

* **Transient (or New):** A newly instantiated Java object that is not associated with any Persistence Context and has no representation in the database [0.1.16]. Hibernate does not track it or issue any SQL for it until you explicitly persist or merge it [0.1.16].
* **Managed (or Persistent):** The entity is currently tracked inside an active Persistence Context (either loaded from the database or newly scheduled via `persist()` / `merge()`) [0.1.16]. In read-write mode, Hibernate runs its Dirty Checking mechanism at flush time and automatically issues `INSERT` or `UPDATE` statements to synchronize any state changes with the database [0.1.16].
* **Detached:** The entity was previously managed, but its Persistence Context was closed or cleared (`clear()`), or the entity was explicitly detached (`detach()` / `evict()`) [0.1.16]. It still represents a database row, but Hibernate no longer tracks it—any modifications made to a detached entity are ignored unless you merge it back into a Persistence Context [0.1.16].
* **Removed:** A previously managed entity that has been marked for deletion via `remove()` [0.1.16]. It remains in the Persistence Context until flush time, when Hibernate issues the corresponding `DELETE` statement to remove the row from the database [0.1.16].

### Summary of SQL Generation

* An entity that passes from **transient** to **managed** is translated into an `INSERT` statement [0.1.17].
* An entity that passes from **managed** to **removed** is translated into a `DELETE` statement [0.1.17].
* An entity that is **managed** and **modified** is handled by Dirty Checking to issue an `UPDATE` statement [0.1.17].

Figures A-6 and A-7 represent the entity state transitions in Hibernate JPA and Hibernate Core ORM [0.1.17]:

![Figure A-6. Hibernate JPA entity state transitions and Spring Data built-in counterparts](./images/figure-a-6.png)
*Figure A-6. Hibernate JPA entity state transitions and Spring Data built-in counterparts* [0.1.17]

![Figure A-7. Hibernate ORM entity state transitions](./images/figure-a-7.png)
*Figure A-7. Hibernate ORM entity state transitions* [0.1.18]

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
