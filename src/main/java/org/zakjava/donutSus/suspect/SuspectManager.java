package org.zakjava.donutSus.suspect;

import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class SuspectManager {

    private final JavaPlugin plugin;
    private final SuspectStore store;
    private final Map<UUID, SuspectEntry> suspects = new LinkedHashMap<>();

    public SuspectManager(JavaPlugin plugin, SuspectStore store) {
        this.plugin = plugin;
        this.store = store;
    }

    public boolean isSuspected(UUID id) {
        return suspects.containsKey(id);
    }

    public void mark(Player p, SuspectReason reason, String note) {
        UUID id = p.getUniqueId();
        if (suspects.containsKey(id)) return;

        SuspectEntry entry = new SuspectEntry(id, p.getName(), reason, System.currentTimeMillis(), note);
        suspects.put(id, entry);

        String n = p.getName();
        plugin.getLogger().info((n != null ? n : id) + " put in /sus: " + reason + (note != null ? " (" + note + ")" : ""));
        store.queueSave(snapshot());
    }

    public boolean remove(UUID id) {
        if (id == null) return false;
        SuspectEntry removed = suspects.remove(id);
        if (removed != null) {
            store.queueSave(snapshot());
            return true;
        }
        return false;
    }

    public Collection<SuspectEntry> getAll() {
        return suspects.values();
    }

    public List<SuspectEntry> snapshot() {
        return new ArrayList<>(suspects.values());
    }

    public void applyLoaded(Collection<SuspectEntry> loaded) {
        if (loaded == null) return;
        for (SuspectEntry e : loaded) {
            if (e == null) continue;
            suspects.putIfAbsent(e.getUuid(), e);
        }
    }
}
