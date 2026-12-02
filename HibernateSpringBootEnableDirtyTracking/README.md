# Item 15: Why and How to Activate Bytecode Enhancement Dirty Tracking

## The Problem
* By default, Hibernate's Dirty Checking scans every attribute of every managed entity in the Persistence Context against a saved snapshot at flush time—causing CPU and memory overhead in large contexts.

## The Solution
* Build-time **Bytecode Enhancement** instruments entity `.class` files so each entity tracks its own attribute changes (`$$_hibernate_tracker`) and reports dirty fields directly during flush.

## Maven Configuration
```xml
<plugin>
  <groupId>org.hibernate.orm</groupId>
  <artifactId>hibernate-maven-plugin</artifactId>
  <version>7.0.10.Final</version>
  <executions>
    <execution>
      <configuration>
        <enableDirtyTracking>true</enableDirtyTracking>
      </configuration>
      <goals>
        <goal>enhance</goal>
      </goals>
    </execution>
  </executions>
</plugin>
```

## Bytecode Enhancement Capabilities
* **`enableDirtyTracking`:** Enables self-dirty tracking on entity attributes.
* **`enableLazyInitialization`:** Enables lazy loading for individual basic scalar attributes (e.g., large `BLOB`/`CLOB` columns).
* **`enableAssociationManagement`:** Automatically synchronizes bidirectional relationships in memory when setting the owning side.
