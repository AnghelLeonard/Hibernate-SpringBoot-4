# Item 97: How to Customize HikariCP Settings

## What It Means
Spring Boot uses **HikariCP** as its default database connection pool. Default settings rarely fit high-traffic production workloads, so you should tune pool size, timeouts, and leak detection, and monitor metrics with **Spring Boot Actuator** or **FlexyPool**.

## Key Takeaways
* Setting `minimum-idle` equal to `maximum-pool-size` creates a fixed-size pool that avoids connection creation delays during traffic spikes.
* Set `leak-detection-threshold` to catch connections that stay checked out for too long.
* Monitor `hikaricp.connections.acquire`, `hikaricp.connections.pending`, and `hikaricp.connections.usage` via Actuator to spot pool bottlenecks.
* Use tools like **FlexyPool** and load testing to empirically determine optimal pool settings.

## Code Examples

### 1. HikariCP Production-Style Configuration (`application.properties`)
```properties
# Pool Sizing (Fixed Size)
spring.datasource.hikari.maximum-pool-size=10
spring.datasource.hikari.minimum-idle=10
spring.datasource.hikari.pool-name=MyAppPool

# Timeouts (milliseconds)
spring.datasource.hikari.connection-timeout=3000
spring.datasource.hikari.validation-timeout=1000
spring.datasource.hikari.max-lifetime=1740000
spring.datasource.hikari.keepalive-time=300000

# Behavior & Diagnostics
spring.datasource.hikari.auto-commit=false
spring.datasource.hikari.leak-detection-threshold=2000

# Optional: Prepared Statement Caching (Example for MySQL)
spring.datasource.hikari.data-source-properties.cachePrepStmts=true
spring.datasource.hikari.data-source-properties.prepStmtCacheSize=250
spring.datasource.hikari.data-source-properties.prepStmtCacheSqlLimit=2048
```

### 2. Custom Connection Pool via `DataSourceBuilder` (Other Pools)
```java
@Bean
@ConfigurationProperties("app.datasource")
public DataSource dataSource() {
    return DataSourceBuilder.create().build();
}
```
