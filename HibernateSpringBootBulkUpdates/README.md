# Item 61: How to Efficiently Batch and Bulk-Update Entities

## Batching Updates

Batching updates in Spring Boot and Hibernate relies on proper configuration properties. Two key aspects must be considered:

### 1. Versioned Entities
If the entities being updated contain a `@Version` property (for optimistic locking to prevent lost updates), ensure the following property is set:

```properties
spring.jpa.properties.hibernate.jdbc.batch_versioned_data=true
```

> **Note:** `hibernate.jdbc.batch_versioned_data` must be explicitly enabled prior to Hibernate 5. Starting with Hibernate 5, it is enabled by default.

### 2. Batch Updates of Parent-Child Relationships
When updates affect a parent-child relationship with `CascadeType.ALL` or `CascadeType.PERSIST`, order the updates to avoid splitting batches across alternating tables:

```properties
spring.jpa.properties.hibernate.order_updates=true
```

Because a JDBC batch can target only one table at a time, switching between parent and child tables prematurely closes the current batch and opens a new one.

---

## Bulk Updates

Bulk operations (`UPDATE` and `DELETE` queries) modify records directly in the database without loading entities into the Persistence Context. While fast, they come with three main caveats:

1. **Outdated Persistence Context:** Bulk updates and deletes bypass the Persistence Context. Flush before executing a bulk operation and clear/close the Persistence Context afterward to avoid stale or unflushed entities.
2. **No Automatic Optimistic Locking:** `@Version` is ignored by Hibernate during bulk operations. Explicitly increment the version column in your JPQL/SQL query if other parts of your application rely on optimistic locking.
3. **No Cascading Removals:** Bulk deletes ignore `CascadeType.REMOVE` and `orphanRemoval = true`. Without a database-level `ON DELETE CASCADE` constraint, deleting parent rows will either throw a `ConstraintViolationException` or leave orphaned child records behind.

### Example: Bulk Updating All Entities

Assuming a bidirectional lazy `@OneToMany` relationship between `Author` and `Book` (both containing a `version` field):

```java
// AuthorRepository
@Transactional
@Modifying(flushAutomatically = true, clearAutomatically = true)
@Query(value = "UPDATE Author a SET a.age = a.age + 1, a.version = a.version + 1")
public int updateInBulk();

// BookRepository
@Transactional
@Modifying(flushAutomatically = true, clearAutomatically = true)
@Query(value = "UPDATE Book b SET b.isbn = 'None', b.version = b.version + 1")
public int updateInBulk();
```

Triggering both from a service method:

```java
@Transactional
public void updateAuthorsAndBooks() {
    authorRepository.updateInBulk();
    bookRepository.updateInBulk();
}
```

Generated SQL:

```sql
UPDATE author a1_0 SET age=(a1_0.age+1), version=(a1_0.version+1)
UPDATE book b1_0 SET isbn='None', version=(b1_0.version+1)
```

### Example: Bulk Updating Filtered Entities

```java
// AuthorRepository
@Transactional
@Modifying(flushAutomatically = true, clearAutomatically = true)
@Query(value = "UPDATE Author a SET a.age = a.age + 1, a.version = a.version + 1 WHERE a IN ?1")
public int updateInBulk(List<Author> authors);

// BookRepository
@Transactional
@Modifying(flushAutomatically = true, clearAutomatically = true)
@Query(value = "UPDATE Book b SET b.isbn = 'None', b.version = b.version + 1 WHERE b.author IN ?1")
public int updateInBulk(List<Author> authors);
```

Service method:

```java
@Transactional
public void updateAuthorsGtAgeAndBooks() {
    List<Author> authors = authorRepository.findGtGivenAge(40);
    authorRepository.updateInBulk(authors);
    bookRepository.updateInBulk(authors);
}
```

Generated SQL:

```sql
UPDATE author a1_0 SET age=(a1_0.age+1), version=(a1_0.version+1) WHERE a1_0.id IN (?,?,…,?)
UPDATE book b1_0 SET isbn='None', version=(b1_0.version+1) WHERE b1_0.author_id IN (?,?,…,?)
```
