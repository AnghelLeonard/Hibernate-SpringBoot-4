# Item 23: How to Lazy Load Entity Attributes via Hibernate Bytecode Enhancement

## Overview
By default, all `@Basic` entity attributes are loaded eagerly. For heavy columns (`@Lob`, `BLOB`, `CLOB`, `VARBINARY`), you can defer loading until the getter is accessed using **Hibernate Bytecode Enhancement**.

## Setup Steps
1. **Enable Bytecode Enhancement in Maven (`pom.xml`):**
   ```xml
   <plugin>
     <groupId>org.hibernate.orm</groupId>
     <artifactId>hibernate-maven-plugin</artifactId>
     <version>${be.version}</version>
     <executions>
       <execution>
         <configuration>
           <enableLazyInitialization>true</enableLazyInitialization>
         </configuration>
         <goals><goal>enhance</goal></goals>
       </execution>
     </executions>
   </plugin>
   ```
2. **Annotate the Attribute with `FetchType.LAZY`:**
   ```java
   @Lob
   @Basic(fetch = FetchType.LAZY)
   private byte[] avatar;
   ```

## Key Caveats & Pitfalls
* **N+1 Queries:** Iterating over a list of entities and calling `getAvatar()` triggers an extra `SELECT` per entity. Use a DTO projection when you need the lazy field across multiple rows.
* **Jackson & OSIV (`LazyInitializationException`):**
  * Disable Open Session in View (`spring.jpa.open-in-view=false`).
  * Without an active session, Jackson serialization of an uninitialized lazy attribute fails.
  * **Workarounds:** Explicitly set the field to `null` inside the read-only transaction and annotate the entity with `@JsonInclude(Include.NON_DEFAULT)`, use a custom `@JsonFilter`, or return a DTO instead of an entity.
