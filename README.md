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

---

## Feature practice (branch `features`)

This branch starts from the solution: all bugs are fixed and all tests pass.
Product wants three new features. For each one, **decide and explain** the
open questions before you write code, and add tests.

1. **Remove metadata.** Add
   `void deleteMetadata(String userId, long itemId, String templateKey)`.
   It removes the item's own instance of the template.
   Decide: who may delete it, what happens if the item has no instance, what
   happens to files that were inheriting it through cascade, and how this
   interacts with `query`.

2. **Paginated query.** Large customers get thousands of results. Add
   `Page query(String userId, String templateKey, List<Filter> filters, int limit, String cursor)`,
   where `Page` holds a list of item ids and a `nextCursor` (null on the last
   page). Passing `cursor = null` returns the first page.
   Decide: what the cursor contains, what a valid `limit` is, whether results
   stay stable if items are added or changed between pages, and how an invalid
   cursor is reported. Keep the old `query` working.

3. **Evolve a template.** Admins need to change templates that are already in
   use. Add `void addField(String templateKey, Field field)` and
   `void removeField(String templateKey, String fieldKey)`.
   Decide: what happens to existing instances when you add a **required**
   field, and what happens to stored values and to queries on a removed field.
   Note that `Template` is currently an immutable record.
