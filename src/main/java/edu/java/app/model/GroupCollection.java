package edu.java.app.model;

public class GroupCollection {
    private final long id;
    private final String name;
    private final long creatorId;
    private final int passwordVersion;

    public GroupCollection(long id, String name, long creatorId, int passwordVersion) {
        this.id = id; this.name = name; this.creatorId = creatorId; this.passwordVersion = passwordVersion;
    }
    public long getId() { return id; }
    public String getName() { return name; }
    public long getCreatorId() { return creatorId; }
    public int getPasswordVersion() { return passwordVersion; }
}
