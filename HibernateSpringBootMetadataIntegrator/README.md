# Item 101: How to Extract Database, Hibernate, and JPA Metadata

## What It Means
Depending on what you need to inspect at runtime or startup, Spring Boot and Hibernate offer three ways to read schema and entity metadata:
1. **JDBC `DatabaseMetaData`** — inspects the *actual physical database* (tables, columns, keys, indexes), even unmapped tables.
2. **Hibernate `Integrator` SPI** — inspects *Hibernate's mapped relational model* (`Metadata` and `Database`) during startup.
3. **JPA `Metamodel`** — inspects *JPA entities and Java attribute types* using standard Jakarta Persistence APIs.

## Key Takeaways
* Use `dataSource.getConnection().getMetaData()` when you want the real database catalog.
* Use Hibernate's `Integrator` registered via `HibernatePropertiesCustomizer` for custom DDL validation or startup inspection.
* Use `entityManager.getMetamodel()` for clean, standard runtime inspection of entity attributes without Hibernate-specific SPIs.

## Code Examples

### 1. Inspect Physical Database via JDBC `DatabaseMetaData`
```java
@Service
public class JdbcDatabaseMetadataService {

    private final DataSource dataSource;

    public JdbcDatabaseMetadataService(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public void inspectCatalog(String schemaPattern) throws SQLException {
        try (Connection conn = dataSource.getConnection()) {
            DatabaseMetaData metaData = conn.getMetaData();
            // Extract tables, columns, primary keys, foreign keys, and indexes
        }
    }
}
```

### 2. Inspect Hibernate Mapped Tables via `Integrator` SPI
```java
@Component
public class DatabaseTableMetadataExtractor implements Integrator {

    private Metadata metadata;
    private Database database;

    @Override
    public void integrate(Metadata metadata, BootstrapContext bootstrapContext,
                          SessionFactoryImplementor sessionFactory) {
        this.metadata = metadata;
        this.database = metadata.getDatabase();
    }

    @Override
    public void disintegrate(SessionFactoryImplementor sessionFactory,
                             SessionFactoryServiceRegistry serviceRegistry) {
        this.metadata = null;
        this.database = null;
    }
}

@Configuration
public class HibernateIntegratorConfig {
    @Bean
    public HibernatePropertiesCustomizer integratorCustomizer(
            DatabaseTableMetadataExtractor extractor) {
        IntegratorProvider provider = () -> List.of(extractor);
        return properties -> properties.put("hibernate.integrator_provider", provider);
    }
}
```

### 3. Inspect JPA Entities at Runtime via `Metamodel`
```java
@Service
public class JpaMetamodelService {

    @PersistenceContext
    private EntityManager entityManager;

    public void printJpaMetamodel() {
        Metamodel metamodel = entityManager.getMetamodel();
        metamodel.getEntities().forEach(entityType ->
            System.out.println("Entity: " + entityType.getName())
        );
    }
}
```
