package org.zakjava.donutSus.spectate;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class SpectateTracker {

    private final Map<UUID, Watch> watching = new ConcurrentHashMap<>();

    public void start(Player spectator, UUID targetId, Location startLoc) {
        watching.put(spectator.getUniqueId(), new Watch(targetId, startLoc));
    }

    public void stop(Player spectator) {
        watching.remove(spectator.getUniqueId());
    }

    public Player getTarget(Player spectator) {
        Watch w = watching.get(spectator.getUniqueId());
        UUID targetId = w != null ? w.targetId : null;
        if (targetId == null) return null;
        return Bukkit.getPlayer(targetId);
    }

    public boolean isWatching(Player spectator) {
        return watching.containsKey(spectator.getUniqueId());
    }

    public UUID getTargetId(Player spectator) {
        Watch w = watching.get(spectator.getUniqueId());
        return w != null ? w.targetId : null;
    }

    public Location getLastLocation(Player spectator) {
        Watch w = watching.get(spectator.getUniqueId());
        return w != null ? w.lastLoc : null;
    }

    public void updateTargetLocation(UUID targetId, Location loc) {
        if (targetId == null || loc == null) return;
        Location safe = loc.clone();
        for (Watch w : watching.values()) {
            if (targetId.equals(w.targetId)) {
                w.lastLoc = safe;
            }
        }
    }

    public List<UUID> getSpectatorsForTarget(UUID targetId) {
        List<UUID> out = new ArrayList<>();
        for (Map.Entry<UUID, Watch> e : watching.entrySet()) {
            if (e.getValue().targetId.equals(targetId)) {
                out.add(e.getKey());
            }
        }
        return out;
    }

    private static class Watch {
        private final UUID targetId;
        private volatile Location lastLoc;

        private Watch(UUID targetId, Location lastLoc) {
            this.targetId = targetId;
            this.lastLoc = lastLoc != null ? lastLoc.clone() : null;
        }
    }
}
