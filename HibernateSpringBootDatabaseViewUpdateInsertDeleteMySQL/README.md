# Item 120: How to Update a Database View

* **Core Idea:** Simple single-table views can support `UPDATE`, `INSERT`, and `DELETE` operations that propagate straight to the underlying table. Leave `@Immutable` off the view entity when updates are allowed.

```java
@Transactional
public void updateAuthorAgeViaView() {
    AuthorAnthologyView author = authorAnthologyViewRepository.findByName("Quartis Young");
    author.setAge(author.getAge() + 1);
}
```
