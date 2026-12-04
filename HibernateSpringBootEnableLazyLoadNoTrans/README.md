# Item 76: Why and How to Avoid the OSIV Anti-Pattern

**Open Session In View (OSIV)** is enabled by default in Spring Boot (`spring.jpa.open-in-view=true`). While it prevents `LazyInitializationException` during view rendering or JSON serialization, it acts as a major performance and architectural anti-pattern in production.

---

## 1. How OSIV Works Internally

When OSIV is enabled, `OpenSessionInViewFilter` binds a Hibernate `Session` (`EntityManager`) to the HTTP request thread from the start of the request until the response is fully rendered:

1. `OpenSessionInViewFilter` opens a `Session` and binds it to `TransactionSynchronizationManager`.
2. The controller invokes the service layer, which executes its `@Transactional` method and commits the transaction.
3. Even though the service transaction commits, the `Session` **remains open** (with flush mode reset to `FlushMode.MANUAL`).
4. During view rendering or Jackson JSON serialization, accessing uninitialized lazy associations triggers additional database queries outside the service transaction—each borrowing a connection and running in auto-commit mode.
5. `OpenSessionInViewFilter` closes the `Session` only after response rendering finishes.

### Production Drawbacks
* **Connection Pool Exhaustion:** Database connections are acquired and held across slow view rendering, network I/O, or external calls, starving concurrent requests.
* **Auto-Commit & N+1 Overhead:** Lazy queries triggered in the web layer run in separate implicit auto-commit transactions with extra round trips and MVCC snapshot overhead.
* **Broken Separation of Concerns:** The web/UI layer silently executes SQL queries, making performance bottlenecks difficult to detect and test.

---

## 2. Disabling OSIV and Fetching Intentionally

Explicitly disable OSIV in `application.properties`:

```properties
spring.jpa.open-in-view=false
```

Once disabled, fetch all required associations intentionally inside `@Transactional(readOnly = true)` service methods using `JOIN FETCH`, `@EntityGraph`, or DTO projections before the `Session` closes.

---

## 3. Handling Unfetched Lazy Associations in JSON Serialization

When returning entities directly from REST controllers without loading lazy relationships, Jackson will trigger lazy loading (or fail with `LazyInitializationException` when OSIV is off).

### Option A: `Hibernate7Module` (`jackson-datatype-hibernate7`)
Configure `Hibernate7Module` so Jackson serializes uninitialized lazy proxies as `null` without touching the database:

```xml
<dependency>
    <groupId>tools.jackson.datatype</groupId>
    <artifactId>jackson-datatype-hibernate7</artifactId>
    <scope>compile</scope>
</dependency>
```

```java
@SpringBootApplication
public class MainApplication {

    public static void main(String[] args) {
        SpringApplication.run(MainApplication.class, args);
    }

    @Bean
    public Hibernate7Module hibernate7Module() {
        return new Hibernate7Module();
    }
}
```

Add `@JsonInclude(JsonInclude.Include.NON_EMPTY)` on the entity class if you want `null` unfetched properties omitted from the JSON payload. *(Note: `Hibernate7Module` handles entity association proxies, not bytecode-enhanced lazy basic/`@Lob` fields.)*

### Option B: Explicit Null/Empty Initialization in the Service Layer
If you do not use `Hibernate7Module`, explicitly set unfetched associations to `null` or an empty collection before returning from the service method:

```java
@Transactional(readOnly = true)
public Author fetchAuthorWithoutBooks() {
    Author author = authorRepository.findByName("Joana Nimar");
    author.setBooks(null); // prevents lazy loading during serialization
    return author;
}
```

---

## 4. Avoid `hibernate.enable_lazy_load_no_trans`

Never enable `spring.jpa.properties.hibernate.enable_lazy_load_no_trans=true` as a workaround for `LazyInitializationException`:

* Every single lazy association access opens a **brand-new temporary `Session`**, borrows a **separate database connection**, and executes in its own **separate transaction**.
* Annotating the caller method with `@Transactional(readOnly = true)` does not prevent this—it consumes an *additional* connection alongside the temporary sessions opened by Hibernate.

---

## Key Takeaways

1. Always set `spring.jpa.open-in-view=false` in `application.properties`.
2. Load needed associations explicitly in the service layer via `JOIN FETCH`, `@EntityGraph`, or DTOs.
3. Use `Hibernate7Module` (or DTOs) to serialize entities safely without triggering lazy queries in the web layer, and never enable `hibernate.enable_lazy_load_no_trans`.
