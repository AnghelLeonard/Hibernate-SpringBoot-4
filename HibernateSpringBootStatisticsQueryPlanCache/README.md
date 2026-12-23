# Item 125: How to Use a Hibernate-Specific Query Plan Cache

* **Core Idea:** Translating JPQL and Criteria queries into SQL takes CPU time. Hibernate's Query Plan Cache (QPC) saves compiled plans (default: 2,048 for entity queries, 128 for native queries) so repeated executions skip recompilation. Make sure the cache size is large enough to hold all your application's queries.

```properties
hibernate.query.plan_cache_max_size=2048
hibernate.query.plan_parameter_metadata_max_size=128
```
