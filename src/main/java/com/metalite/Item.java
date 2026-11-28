package com.metalite;

/** A file or folder. Root folders have parentId == null. */
public record Item(long id, String name, String ownerId, Long parentId, boolean isFolder) {}
