# Item 59: Batching Entities Concurrently

Executing independent insert batches in parallel across multiple database connections can dramatically reduce total processing time for large datasets.

---

## 1. Concurrent Batching with `CompletableFuture`

Because each async thread requires its own database connection and transaction, use `TransactionTemplate` alongside a bounded custom `ExecutorService` (never use `ForkJoinPool.commonPool()` for blocking JDBC I/O).

### Configure Connection Pool (`application.properties`)

Ensure the connection pool size exceeds your maximum worker threads to prevent connection starvation:

```properties
spring.datasource.hikari.maximumPoolSize=10
spring.datasource.hikari.minimumIdle=10
```

### `BatchExecutor` Implementation

```java
@Component
public class BatchExecutor<T> {

    private static final Logger logger = Logger.getLogger(BatchExecutor.class.getName());

    @Value("${spring.jpa.properties.hibernate.jdbc.batch_size}")
    private int batchSize;

    private final TransactionTemplate txTemplate;
    private final EntityManager entityManager;

    private static final ExecutorService executor = new ThreadPoolExecutor(
            4, // core threads
            8, // max threads (keep below HikariCP pool max)
            30L, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(50), // bounded queue to prevent OOM
            new ThreadPoolExecutor.CallerRunsPolicy() // backpressure fallback
    );

    public BatchExecutor(TransactionTemplate txTemplate, EntityManager entityManager) {
        this.txTemplate = txTemplate;
        this.entityManager = entityManager;
    }

    public <S extends T> void saveInBatch(List<S> entities)
            throws InterruptedException, ExecutionException {

        final AtomicInteger count = new AtomicInteger();
        CompletableFuture<?>[] futures = entities.stream()
                .collect(Collectors.groupingBy(c -> count.getAndIncrement() / batchSize))
                .values()
                .stream()
                .map(list -> executeBatch(list)
                        .thenRun(() -> System.out.println("Batch saved and committed successfully!"))
                        .exceptionally(throwable -> {
                            System.err.println("Batch failed and rolled back safely: " + throwable.getMessage());
                            return null;
                        })
                ).toArray(CompletableFuture[]::new);

        CompletableFuture<Void> run = CompletableFuture.allOf(futures);
        StopWatch timer = new StopWatch();
        timer.start();
        run.get();
        timer.stop();

        logger.info(() -> "
Total batch time: " + timer.getTotalTimeMillis()
                + " ms (" + timer.getTotalTimeSeconds() + " s)");
    }

    public <S extends T> CompletableFuture<Void> executeBatch(List<S> list) {
        return CompletableFuture.runAsync(() -> {
            txTemplate.executeWithoutResult(status -> {
                for (S entity : list) {
                    entityManager.persist(entity);
                }
            });
        }, executor);
    }
}
```

---

## 2. Concurrent Batching with Virtual Threads & Structured Concurrency

Virtual threads are lightweight and should not be pooled, so use a `Semaphore` to cap concurrent database access to your HikariCP pool capacity:

```java
private static final Semaphore dbConn = new Semaphore(8, true);

public <S extends T> int executeBatch(List<S> list) throws InterruptedException {
    int pos = 0;
    List<Subtask<Integer>> subtasks = new ArrayList<>();

    try (var scope = open(Joiner.<Integer>allSuccessfulOrThrow())) {
        while ((pos + batchSize) < list.size()) {
            int cpos = pos;
            Subtask<Integer> subtask = scope.fork(() -> {
                dbConn.acquire();
                try {
                    return batch(list.subList(cpos, cpos + batchSize));
                } finally {
                    dbConn.release();
                }
            });
            subtasks.add(subtask);
            pos = pos + batchSize;
        }

        if (pos < list.size()) {
            int cpos = pos;
            Subtask<Integer> subtask = scope.fork(() -> {
                dbConn.acquire();
                try {
                    return batch(list.subList(cpos, list.size()));
                } finally {
                    dbConn.release();
                }
            });
            subtasks.add(subtask);
        }

        scope.join();
        return subtasks.stream()
                .mapToInt(Subtask::get)
                .sum();
    }
}
```

### Combining `CompletableFuture` with Virtual Threads

```java
public class VirtualThreadBatcher<T> {

    private final Semaphore databasePermits = new Semaphore(8);
    private final ExecutorService virtualExecutor = Executors.newVirtualThreadPerTaskExecutor();

    public <S extends T> CompletableFuture<Void> executeBatch(List<S> list) {
        return CompletableFuture.runAsync(() -> {
            try {
                databasePermits.acquire();
                txTemplate.executeWithoutResult(status -> {
                    // database write operations here
                });
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException(e);
            } finally {
                databasePermits.release();
            }
        }, virtualExecutor);
    }
}
```

> **Key Caveats:**
> * Global rollback across independent async transactions is difficult to coordinate; design batches to be idempotent or safely retryable.
> * Avoid `ForkJoinPool` for database batching—it is designed for CPU-bound work-stealing tasks, not blocking I/O.

---
<sub>*Brief summary generated by AI based on Spring Boot Persistence Best Practices, Second Edition.*</sub>