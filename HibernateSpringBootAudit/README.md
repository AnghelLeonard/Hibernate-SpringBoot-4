# Item 98: How to Track Creation/Modification Times and Users

## What It Means
Auditing tracks **when** a database row was created or updated and **who** made the change. You put four shared fields (`created`, `createdBy`, `lastModified`, `lastModifiedBy`) inside a `@MappedSuperclass` called `BaseEntity`, and Spring Data JPA or Hibernate fills them in automatically.

## Key Takeaways
* Put shared audit fields in an abstract `@MappedSuperclass` so every entity can inherit them.
* **Spring Data JPA Auditing** uses `@CreatedDate`, `@LastModifiedDate`, `@CreatedBy`, and `@LastModifiedBy` alongside `AuditingEntityListener` and an `AuditorAware` bean.
* **Hibernate-only Auditing** uses `@CreationTimestamp` and `@UpdateTimestamp` for dates, plus custom `@ValueGenerationType` annotations backed by `BeforeExecutionGenerator` for users.

## Code Examples

### 1. Spring Data JPA Auditing (`BaseEntity`)
```java
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity<U> {

    @Id
    protected Long id;

    @CreatedDate
    protected Instant created;

    @CreatedBy
    protected U createdBy;

    @LastModifiedDate
    protected Instant lastModified;

    @LastModifiedBy
    protected U lastModifiedBy;
}
```

### 2. Provide Current User (`AuditorAware`) & Enable Auditing
```java
public class AuditorAwareImpl implements AuditorAware<String> {
    @Override
    public Optional<String> getCurrentAuditor() {
        // Fetch current user from Spring Security in production
        return Optional.of("mark1990");
    }
}

@SpringBootApplication
@EnableJpaAuditing(auditorAwareRef = "auditorAware")
public class MainApplication {
}
```

### 3. Hibernate-Only Approach (`BaseEntity`)
```java
@MappedSuperclass
public abstract class BaseEntity<U> {

    @Id
    protected Long id;

    @CreationTimestamp
    protected Instant created;

    @UpdateTimestamp
    protected Instant lastModified;

    @CreatedBy // Custom @ValueGenerationType annotation
    protected U createdBy;

    @ModifiedBy // Custom @ValueGenerationType annotation
    protected U lastModifiedBy;
}
```
