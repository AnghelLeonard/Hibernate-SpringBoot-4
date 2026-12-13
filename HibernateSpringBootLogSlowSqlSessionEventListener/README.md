# Item 95: How to Log Slow Queries with a Threshold

## What It Means
Instead of logging every query, you can log only the ones that take longer than a set time limit (threshold). You can do this via **Hibernate**, **DataSource-Proxy**, or **Hypersistence Optimizer**.

## Key Takeaways
* **Hibernate's built-in setting** (`hibernate.log_slow_query`) is the easiest way to log slow JPA queries in milliseconds.
* **DataSource-Proxy** intercepts all JDBC calls (both JPA and `JdbcTemplate`). Extending `SLF4JQueryLoggingListener` (`afterQuery`) logs the **true total execution time** after the query finishes, whereas the built-in `SlowQueryListener` fires mid-query and caps the logged time at the threshold.
* Use Hibernate `PreLoadEventListener` and `PostLoadEventListener` to measure Java-side entity creation time separately from database query time.

## Code Examples

### 1. Hibernate Built-In Slow Query Log (`application.properties`)
```properties
# Log queries slower than 25 ms (configurable via environment variable)
spring.jpa.properties.hibernate.log_slow_query=${SLOW_QUERY_LIMIT:25}
logging.level.org.hibernate.SQL_SLOW=INFO
```

### 2. DataSource-Proxy Custom `afterQuery()` Listener
```java
private static final long THRESHOLD_MILLIS = 30;

SLF4JQueryLoggingListener listener = new SLF4JQueryLoggingListener() {
    @Override
    public void afterQuery(ExecutionInfo execInfo, List<QueryInfo> queryInfoList) {
        if (THRESHOLD_MILLIS <= execInfo.getElapsedTime()) {
            logger.info("Slow SQL detected ...");
            super.afterQuery(execInfo, queryInfoList);
        }
    }
};
listener.setLogLevel(SLF4JLogLevel.WARN);

this.dataSource = ProxyDataSourceBuilder.create(dataSource)
    .name("DATA_SOURCE_PROXY")
    .multiline()
    .listener(listener)
    .build();
```

### 3. Third-Party Spring Boot Starter (`application.properties`)
```properties
# Requires com.github.gavlyukovskiy:datasource-decorator-spring-boot-starter
decorator.datasource.datasource-proxy.logging=slf4j
decorator.datasource.datasource-proxy.slow-query.enable-logging=true
decorator.datasource.datasource-proxy.slow-query.threshold=1
decorator.datasource.datasource-proxy.slow-query.log-level=WARN
```
