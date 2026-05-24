package org.zakjava.donutSus.suspect;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.concurrent.TimeUnit;

public class SuspectStore {

    private final JavaPlugin plugin;
    private final File file;
    private final Object lock = new Object();
    private volatile List<SuspectEntry> pending;
    private volatile ScheduledTask saveTask;

    public SuspectStore(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "suspects.yml");
    }

    public void loadAsync(Consumer<List<SuspectEntry>> cb) {
        plugin.getServer().getAsyncScheduler().runNow(plugin, t -> {
            List<SuspectEntry> loaded = loadFromDisk();
            plugin.getServer().getGlobalRegionScheduler().run(plugin, g -> cb.accept(loaded));
        });
    }

    public void queueSave(List<SuspectEntry> snapshot) {
        if (snapshot == null) return;
        synchronized (lock) {
            pending = snapshot;
        }

        if (saveTask != null) return;
        saveTask = plugin.getServer().getAsyncScheduler().runDelayed(plugin, t -> {
            List<SuspectEntry> toSave;
            synchronized (lock) {
                toSave = pending;
                pending = null;
                saveTask = null;
            }
            if (toSave != null) {
                saveNow(toSave);
            }
        }, 2, TimeUnit.SECONDS);
    }

    public void saveNow(Collection<SuspectEntry> snapshot) {
        if (snapshot == null) return;
        if (!plugin.getDataFolder().exists()) {
            // lazy create
            plugin.getDataFolder().mkdirs();
        }

        YamlConfiguration cfg = new YamlConfiguration();
        for (SuspectEntry e : snapshot) {
            String base = "suspects." + e.getUuid();
            cfg.set(base + ".name", e.getName());
            cfg.set(base + ".reason", e.getReason().name());
            cfg.set(base + ".addedAt", e.getAddedAt());
            cfg.set(base + ".note", e.getNote());
        }

        try {
            cfg.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Failed saving suspects.yml: " + ex.getMessage());
        }
    }

    private List<SuspectEntry> loadFromDisk() {
        List<SuspectEntry> out = new ArrayList<>();
        if (!file.exists()) return out;

        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection sec = cfg.getConfigurationSection("suspects");
        if (sec == null) return out;

        for (String key : sec.getKeys(false)) {
            UUID id;
            try {
                id = UUID.fromString(key);
            } catch (IllegalArgumentException bad) {
                continue;
            }

            String name = sec.getString(key + ".name");
            String reasonRaw = sec.getString(key + ".reason");
            SuspectReason reason = SuspectReason.FINDING_BASES;
            if (reasonRaw != null) {
                try {
                    reason = SuspectReason.valueOf(reasonRaw);
                } catch (IllegalArgumentException ignored) {
                }
            }
            long addedAt = sec.getLong(key + ".addedAt", System.currentTimeMillis());
            String note = sec.getString(key + ".note");

            out.add(new SuspectEntry(id, name, reason, addedAt, note));
        }

        return out;
    }
}
