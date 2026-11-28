# metalite

A tiny in-memory **metadata service** for a cloud file store. Admins define
metadata *templates* (e.g. `contract` with typed fields `vendor`, `amount`,
`signedOn`, `status`). Users attach template *instances* to files and folders,
update them with optimistic locking, and query files by metadata values.

```
src/main/java/com/metalite/
  Template, Field, FieldType      template definitions
  MetadataInstance                values of one template on one item (+ version)
  Item, Role                      file tree and sharing roles
  Filter                          query conditions (EQ / GT / LT)
  Validator                       checks values against a template
  MetadataService                 the public API
  Errors                          exceptions
src/test/java/com/metalite/       JUnit 5 tests
```

Run the tests (Java 17+, Maven 3.8+):

```
mvn -q test
```

## Your task (mock AI Coding interview)

Treat this as a codebase you just joined. Use whatever AI assistant you like,
and talk through what you're doing.

1. **Get oriented.** Run the test suite. Some tests fail. Find out why and fix
   the underlying bugs (fix the code, not the tests).
2. **Feature: cascading metadata.** Customers want to tag a whole folder once
   (e.g. every file in `/contracts/acme` gets `vendor = Acme`). Add
   `void enableCascade(String userId, long folderId, String templateKey)`.
   After it is enabled, reading that template on any item below the folder
   returns the item's own instance if it has one, otherwise the instance from
   the nearest ancestor folder with cascade enabled for that template.
   Decide (and explain) who may enable it, what happens if the folder has no
   instance of the template, whether `query` should see cascaded values, and
   which exceptions are thrown. Add tests.
3. **If time allows:** `query` gets slow when there are many items with
   metadata. Take a look and suggest or implement an improvement.
