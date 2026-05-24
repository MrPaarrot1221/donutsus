package org.zakjava.donutSus.listener;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.zakjava.donutSus.spectate.SpectateTracker;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SpectateRestrictionListener implements Listener {

    private final JavaPlugin plugin;
    private final SpectateTracker spectate;
    private final boolean enabled;
    private final int maxDist;
    private final String actionbar;
    private final Map<UUID, Long> lastWarn = new HashMap<>();

    public SpectateRestrictionListener(JavaPlugin plugin, SpectateTracker spectate) {
        this.plugin = plugin;
        this.spectate = spectate;
        FileConfiguration cfg = plugin.getConfig();
        enabled = cfg.getBoolean("spectator-restriction.enabled", true);
        maxDist = cfg.getInt("spectator-restriction.max-distance", 100);
        String raw = cfg.getString("spectator-restriction.actionbar-message", "&cStay within 100 blocks of the player.");
        actionbar = ChatColor.translateAlternateColorCodes('&', raw);
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent e) {
        if (!enabled) return;
        Player p = e.getPlayer();
        double maxSq = maxDist * maxDist;

        if (spectate.isWatching(p)) {
            if (p.getGameMode() != GameMode.SPECTATOR) {
                spectate.stop(p);
            }

            Location lastLoc = spectate.getLastLocation(p);
            if (lastLoc != null) {
                if (!p.getWorld().equals(lastLoc.getWorld())
                    || p.getLocation().distanceSquared(lastLoc) > maxSq) {
                    bounce(p, lastLoc);
                }
            }
        }

        Location here = p.getLocation().clone();
        spectate.updateTargetLocation(p.getUniqueId(), here);

        for (UUID specId : spectate.getSpectatorsForTarget(p.getUniqueId())) {
            Player spec = Bukkit.getPlayer(specId);
            if (spec == null) continue;
            spec.getScheduler().run(plugin, t -> {
                if (!spec.isOnline()) return;
                if (spec.getGameMode() != GameMode.SPECTATOR) {
                    spectate.stop(spec);
                    return;
                }
                if (!spec.getWorld().equals(here.getWorld())
                    || spec.getLocation().distanceSquared(here) > maxSq) {
                    bounce(spec, here);
                }
            }, () -> {});
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        spectate.stop(e.getPlayer());
        lastWarn.remove(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onGameMode(PlayerGameModeChangeEvent e) {
        if (e.getNewGameMode() != GameMode.SPECTATOR) {
            spectate.stop(e.getPlayer());
        }
    }

    private void bounce(Player p, Location loc) {
        if (loc == null) return;
        p.teleport(loc);
        warn(p);
    }

    private void warn(Player p) {
        long now = System.currentTimeMillis();
        UUID id = p.getUniqueId();
        Long last = lastWarn.get(id);
        if (last != null && (now - last) < 1200) return;
        lastWarn.put(id, now);

        if (actionbar != null && !actionbar.isBlank()) {
            p.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(actionbar));
        }
        p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.9f, 1.0f);
    }
}
