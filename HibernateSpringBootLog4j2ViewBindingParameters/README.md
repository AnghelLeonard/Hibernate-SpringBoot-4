# Item 93: How to Log Binding and Extracted Parameters

## What It Means
By default, Hibernate logs SQL with `?` placeholders (e.g., `WHERE id = ?`). To debug issues, you often need to see the actual values sent to the database (**binding parameters**) and returned from it (**extracted values**).

## Key Takeaways
* Avoid setting `logging.level.root=TRACE` because it floods your console with noise.
* Target only Hibernate's `bind` and `extract` loggers at `TRACE` level.
* For `JdbcTemplate`, use `JdbcTemplate` (`DEBUG`) and `StatementCreatorUtils` (`TRACE`).

## Code Examples

### 1. JPA / Hibernate (`application.properties`)
```properties
logging.level.root=INFO
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true

# Show actual parameter values
logging.level.org.hibernate.orm.jdbc.bind=TRACE
logging.level.org.hibernate.orm.jdbc.extract=TRACE
```

### 2. Logback Configuration (`logback-spring.xml`)
```xml
<logger name="org.hibernate.orm.jdbc.bind" level="trace" additivity="false">
    <appender-ref ref="Console" />
</logger>

<logger name="org.hibernate.orm.jdbc.extract" level="trace" additivity="false">
    <appender-ref ref="Console" />
</logger>
```

### 3. Spring `JdbcTemplate` (`logback-spring.xml`)
```xml
<logger name="org.springframework.jdbc.core.JdbcTemplate" level="DEBUG" />
<logger name="org.springframework.jdbc.core.StatementCreatorUtils" level="TRACE" />
```
