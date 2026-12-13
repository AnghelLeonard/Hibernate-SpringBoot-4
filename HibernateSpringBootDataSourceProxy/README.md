# Item 94: How to Log Full Query Details

## What It Means
When you need more than just SQL text and parameters—such as **execution time**, **connection ID**, **batch size**, and **success/failure status**—wrap your `DataSource` with **DataSource-Proxy** or **P6Spy**.

## Key Takeaways
* **DataSource-Proxy** wraps your `DataSource` bean in Java and provides rich, customizable listeners.
* **P6Spy** intercepts JDBC calls via driver URL changes with zero Java code changes.

## Code Examples

### 1. Using DataSource-Proxy
```java
this.dataSource = ProxyDataSourceBuilder.create(dataSource)
    .name("DATA_SOURCE_PROXY")
    .logQueryBySlf4j(SLF4JLogLevel.INFO)
    .multiline()
    .build();
```

### 2. Using P6Spy (`application.properties`)
```properties
# PostgreSQL example
spring.datasource.url=jdbc:p6spy:postgresql://localhost:5432/bookstoredb
spring.datasource.driverClassName=com.p6spy.engine.spy.P6SpyDriver
```
