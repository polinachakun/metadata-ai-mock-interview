package com.metalite;

import com.metalite.Errors.ConflictException;
import com.metalite.Errors.NotFoundException;
import com.metalite.Errors.PermissionDeniedException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory metadata service: a file tree with sharing, metadata templates,
 * metadata instances attached to items, and metadata queries.
 */
public class MetadataService {
    private final Map<String, Template> templates = new HashMap<>();
    private final Map<Long, Item> items = new HashMap<>();
    private final Map<String, Long> roots = new HashMap<>();
    /** itemId -> (userId -> role). Grants on a folder apply to everything below it. */
    private final Map<Long, Map<String, Role>> grants = new HashMap<>();
    /** itemId -> (templateKey -> instance) */
    private final Map<Long, Map<String, MetadataInstance>> metadata = new HashMap<>();
    private final AtomicLong ids = new AtomicLong(1);

    // ------------------------------------------------------------- tree
    public long createUser(String userId) {
        Item root = new Item(ids.getAndIncrement(), "", userId, null, true);
        items.put(root.id(), root);
        roots.put(userId, root.id());
        return root.id();
    }

    public long createFolder(String userId, long parentId, String name) {
        return addItem(userId, parentId, name, true);
    }

    public long createFile(String userId, long parentId, String name) {
        return addItem(userId, parentId, name, false);
    }

    private long addItem(String userId, long parentId, String name, boolean folder) {
        Item parent = require(parentId, userId, Role.EDITOR);
        if (!parent.isFolder()) throw new IllegalArgumentException("parent is not a folder");
        Item item = new Item(ids.getAndIncrement(), name, parent.ownerId(), parentId, folder);
        items.put(item.id(), item);
        return item.id();
    }

    /** Only the owner can share. */
    public void share(String userId, long itemId, String targetUser, Role role) {
        require(itemId, userId, Role.OWNER);
        if (role == Role.OWNER) throw new IllegalArgumentException("cannot grant OWNER");
        grants.computeIfAbsent(itemId, k -> new HashMap<>()).put(targetUser, role);
    }

    // ------------------------------------------------------- permissions
    private Item get(long itemId) {
        Item item = items.get(itemId);
        if (item == null) throw new NotFoundException("item " + itemId);
        return item;
    }

    /** Strongest of: OWNER if owner, any grant on the item or any ancestor. Null = no access. */
    Role effectiveRole(long itemId, String userId) {
        Item item = get(itemId);
        if (item.ownerId().equals(userId)) return Role.OWNER;
        Role best = null;
        for (Long cur = itemId; cur != null; cur = items.get(cur).parentId()) {
            Role r = grants.getOrDefault(cur, Map.of()).get(userId);
            if (r != null && (best == null || r.atLeast(best))) best = r;
        }
        return best;
    }

    private Item require(long itemId, String userId, Role needed) {
        Item item = get(itemId);
        Role r = effectiveRole(itemId, userId);
        if (r == null || !r.atLeast(needed)) {
            throw new PermissionDeniedException(userId + " needs " + needed + " on " + itemId);
        }
        return item;
    }

    // ---------------------------------------------------------- templates
    public void createTemplate(Template t) {
        if (templates.putIfAbsent(t.key(), t) != null) {
            throw new ConflictException("template exists: " + t.key());
        }
    }

    private Template template(String key) {
        Template t = templates.get(key);
        if (t == null) throw new NotFoundException("template " + key);
        return t;
    }

    // ----------------------------------------------------------- metadata
    /** Attach a new instance of a template to an item. Requires EDITOR. */
    public MetadataInstance applyMetadata(String userId, long itemId, String templateKey,
                                          Map<String, String> values) {
        require(itemId, userId, Role.EDITOR);
        Template t = template(templateKey);
        Validator.validateNew(t, values);
        Map<String, MetadataInstance> onItem = metadata.computeIfAbsent(itemId, k -> new HashMap<>());
        if (onItem.containsKey(templateKey)) {
            throw new ConflictException(templateKey + " already applied to " + itemId);
        }
        MetadataInstance inst = new MetadataInstance(templateKey, values, 1);
        onItem.put(templateKey, inst);
        return inst;
    }

    /**
     * Change some fields of an existing instance. {@code expectedVersion} must equal
     * the current version (optimistic locking), otherwise ConflictException.
     * A null value removes an optional field. Requires EDITOR.
     */
    public MetadataInstance updateMetadata(String userId, long itemId, String templateKey,
                                           Map<String, String> changes, int expectedVersion) {
        require(itemId, userId, Role.EDITOR);
        Template t = template(templateKey);
        MetadataInstance current = instance(itemId, templateKey);
        if (current.version() != expectedVersion) {
            throw new ConflictException("stale version " + expectedVersion + ", current " + current.version());
        }
        Validator.validateChanges(t, changes);
        Map<String, String> merged = new HashMap<>(current.values());
        changes.forEach((k, v) -> {
            if (v == null) merged.remove(k); else merged.put(k, v);
        });
        MetadataInstance updated = new MetadataInstance(templateKey, merged, current.version());
        metadata.get(itemId).put(templateKey, updated);
        return updated;
    }

    /** Read an item's own instance of a template. Requires VIEWER. */
    public MetadataInstance getMetadata(String userId, long itemId, String templateKey) {
        require(itemId, userId, Role.VIEWER);
        return instance(itemId, templateKey);
    }

    private MetadataInstance instance(long itemId, String templateKey) {
        MetadataInstance inst = metadata.getOrDefault(itemId, Map.of()).get(templateKey);
        if (inst == null) throw new NotFoundException(templateKey + " on item " + itemId);
        return inst;
    }

    // -------------------------------------------------------------- query
    /**
     * Ids of items the user can view that have an instance of the template
     * matching ALL filters, sorted by id.
     */
    public List<Long> query(String userId, String templateKey, List<Filter> filters) {
        template(templateKey);
        List<Long> result = new ArrayList<>();
        for (Map.Entry<Long, Map<String, MetadataInstance>> e : metadata.entrySet()) {
            MetadataInstance inst = e.getValue().get(templateKey);
            if (inst == null || !matches(inst, filters)) continue;
            Role r = effectiveRole(e.getKey(), userId);
            if (r != null) result.add(e.getKey());
        }
        result.sort(null);
        return result;
    }

    private static boolean matches(MetadataInstance inst, List<Filter> filters) {
        for (Filter f : filters) {
            String v = inst.values().get(f.field());
            if (v == null) return false;
            int cmp = v.compareTo(f.value());
            boolean ok = switch (f.op()) {
                case EQ -> cmp == 0;
                case GT -> cmp > 0;
                case LT -> cmp < 0;
            };
            if (!ok) return false;
        }
        return true;
    }
}
