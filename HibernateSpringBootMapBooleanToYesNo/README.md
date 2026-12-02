# Item 16: How to Map a `Boolean` to a `Yes`/`No`

## The Scenario
* A legacy database stores boolean flags in a `VARCHAR(3)` column as `"Yes"` or `"No"`, and the schema cannot be altered to use native `BOOLEAN` or `TINYINT` types.

## The Solution (`AttributeConverter`)
* Implement `AttributeConverter<Boolean, String>` to translate between Java `Boolean` values and database `"Yes"`/`"No"` strings.

```java
@Converter(autoApply = true)
public class BooleanConverter implements AttributeConverter<Boolean, String> {

    @Override
    public String convertToDatabaseColumn(Boolean attr) {
        return (attr == null || !attr) ? "No" : "Yes";
    }

    @Override
    public Boolean convertToEntityAttribute(String dbData) {
        return !"No".equals(dbData);
    }
}
```

## Configuration Notes
* **`@Converter(autoApply = true)`:** Applies automatically to all `Boolean` entity attributes.
* **Selective Mapping:** Set `autoApply = false` and annotate specific fields with `@Convert(converter = BooleanConverter.class)`.
* **Single-Character `Y`/`N` Alternative:** If the column stores `"Y"`/`"N"`, use `@JdbcTypeCode(java.sql.Types.VARCHAR)` on the `Boolean` field instead of a custom converter.
* Cannot be applied to attributes annotated with `@Enumerated`.
