# Item 85: How About the Universally Unique Identifier (UUID)?

For distributed systems, **UUIDv7** is much better than **UUIDv4**. UUIDv4 is completely random, causing B-tree index fragmentation (page splits). UUIDv7 starts with a timestamp, keeping inserts time-ordered while still allowing decentralized ID generation:

```java
@Entity
public class Author implements Serializable {
    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;
}
```