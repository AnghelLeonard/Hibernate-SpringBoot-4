# Item 72: Why Spring Ignores `@Transactional`

Spring manages `@Transactional` boundaries using runtime proxies (`AdviceMode.PROXY`, typically CGLIB subclasses in Spring Boot) that intercept external method calls via `TransactionInterceptor`.

---

## 6 Reasons Spring Ignores `@Transactional` or Rollbacks

1. **Self-Invocation (Same-Class Calls):**
   Calling a `@Transactional` method from another method inside the same bean bypasses the Spring proxy and invokes `this.method()` directly.
2. **Non-Public Visibility:**
   Placing `@Transactional` on `private`, `protected`, or package-private methods is silently ignored by default proxy interception. Always use `public` methods.
3. **`final` or `static` Methods:**
   CGLIB proxies work by subclassing your bean at runtime. Because `final` and `static` methods cannot be overridden in Java, the proxy cannot apply transaction advice (unless using AspectJ weaving via `@EnableTransactionManagement(mode = AdviceMode.ASPECTJ)`).
4. **Manual Instantiation (`new`):**
   Objects created with `new MyService()` are not Spring-managed beans and have no transaction proxy wrapping them.
5. **Swallowing Runtime Exceptions:**
   Catching a `RuntimeException` inside a `try-catch` block without rethrowing it prevents `TransactionInterceptor` from detecting the failure, causing Spring to commit the transaction.
6. **Unconfigured Checked Exceptions:**
   By default, Spring only rolls back on unchecked exceptions (`RuntimeException` and `Error`). Checked exceptions commit unless explicitly configured via `@Transactional(rollbackFor = IOException.class)`.

---

## Fixing Self-Invocation

Move the transactional method into a dedicated Spring bean and declare it `public`:

```java
@Service
public class AuthorService {
    private final AuthorRepository authorRepository;

    public AuthorService(AuthorRepository authorRepository) {
        this.authorRepository = authorRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public long persistAuthor(Author author) {
        authorRepository.save(author);
        return authorRepository.count();
    }
}
```

```java
@Service
public class BookstoreService {
    private final AuthorService authorService;

    public BookstoreService(AuthorService authorService) {
        this.authorService = authorService;
    }

    public void mainAuthor() {
        Author author = new Author();
        authorService.persistAuthor(author); // Routed through Spring proxy
        notifyAuthor(author);
    }
}
```

### Additional Transactional Pitfalls to Monitor
Even when `@Transactional` is active, watch for misconfigured propagation levels, `LazyInitializationException`, N+1 queries, long-running transactions, OSIV side effects, and modifying detached entities.
