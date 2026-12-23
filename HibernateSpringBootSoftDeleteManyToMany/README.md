# Item 117: How to Use Hibernate-Specific Soft Deletes Support

* **Core Idea:** Soft deletion marks a row as deleted (using a boolean or timestamp column) instead of physically removing it from the database.
* **Static approach (`@SQLDelete` + `@SQLRestriction`):** Replaces `DELETE` with an `UPDATE` and automatically filters out deleted rows from entity queries.
* **Modern approach (`@SoftDelete`):** Introduced in Hibernate 6.4 to manage soft deletes natively, though `*-to-One` relationships on `@SoftDelete` entities cannot be `LAZY`.
* **Dynamic approach (`@FilterDef` + `@Filter`):** Lets you toggle visibility of deleted rows at runtime (for example, in an admin dashboard).

```java
@Entity
@SQLDelete(sql = "UPDATE book SET deleted = true WHERE id = ?")
@SQLRestriction("deleted = false")
public class Book extends BaseEntity implements Serializable { ... }
```
