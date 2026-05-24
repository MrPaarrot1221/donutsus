package org.zakjava.donutSus.suspect;

import java.util.UUID;

public class SuspectEntry {
    private final UUID uuid;
    private final String name;
    private final SuspectReason reason;
    private final long addedAt;
    private final String note;

    public SuspectEntry(UUID uuid, String name, SuspectReason reason, long addedAt, String note) {
        this.uuid = uuid;
        this.name = name;
        this.reason = reason;
        this.addedAt = addedAt;
        this.note = note;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public SuspectReason getReason() {
        return reason;
    }

    public long getAddedAt() {
        return addedAt;
    }

    public String getNote() {
        return note;
    }
}
