# Item 96: Log Transactions and Repository Method Execution Time

## What It Means
To see the full picture of data-access performance, you can log **transaction lifecycle events** (commit/completion) and measure how long individual **Spring Data repository methods** take to run.

## Key Takeaways
* Enable `org.springframework.orm.jpa=DEBUG` and `com.zaxxer.hikari=DEBUG` to see transaction and connection pool activity.
* Use `TransactionSynchronization` (globally via AOP or per-method) to hook into `beforeCommit`, `afterCommit`, `beforeCompletion`, and `afterCompletion`.
* Use an `@Around` AOP aspect on `Repository+` to time every repository method call without swallowing exceptions.

## Code Examples

### 1. Log Transaction & HikariCP Activity (`application.properties`)
```properties
logging.level.org.springframework.orm.jpa=DEBUG
logging.level.com.zaxxer.hikari.HikariConfig=DEBUG
logging.level.com.zaxxer.hikari=DEBUG
```

### 2. Method-Level Transaction Callbacks
```java
@Transactional
public void updateAuthor() {
    TransactionSynchronizationManager.registerSynchronization(
        new TransactionSynchronization() {
            @Override
            public void beforeCommit(boolean readOnly) {
                logger.info("Before commit ...");
            }
            @Override
            public void afterCommit() {
                logger.info("After commit ...");
            }
        }
    );

    Author author = authorRepository.findById(1L).orElseThrow();
    author.setAge(51);
}
```

### 3. Time Repository Methods with AOP
```java
@Aspect
@Component
public class RepositoryProfiler {

    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    @Pointcut("execution(public * org.springframework.data.repository.Repository+.*(..))")
    public void intercept() {}

    @Around("intercept()")
    public Object profile(ProceedingJoinPoint joinPoint) throws Throwable {
        long startMs = System.currentTimeMillis();
        try {
            return joinPoint.proceed();
        } catch (Throwable e) {
            logger.error(e.getMessage(), e);
            throw e;
        } finally {
            long elapsedMs = System.currentTimeMillis() - startMs;
            logger.info("{}.{}: Execution time: {} ms",
                joinPoint.getTarget(), joinPoint.getSignature(), elapsedMs);
        }
    }
}
```
