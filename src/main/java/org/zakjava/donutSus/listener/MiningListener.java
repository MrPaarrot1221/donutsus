package org.zakjava.donutSus.listener;

import org.bukkit.GameMode;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.zakjava.donutSus.suspect.SuspectManager;
import org.zakjava.donutSus.suspect.SuspectReason;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MiningListener implements Listener {

    private final JavaPlugin plugin;
    private final SuspectManager suspectMgr;
    private final Map<UUID, MiningState> states = new HashMap<>();
    private final Map<UUID, Long> recentDeepLogout = new HashMap<>();

    private int deepY;
    private int shallowY;
    private int deepTripThreshold;
    private int deepLogoutWindowSec;
    private int continuousMiningSec;
    private int idleResetSec;
    private boolean trackCreative;

    public MiningListener(JavaPlugin plugin, SuspectManager suspectMgr) {
        this.plugin = plugin;
        this.suspectMgr = suspectMgr;
        readCfg();
    }

    private void readCfg() {
        FileConfiguration cfg = plugin.getConfig();
        deepY = cfg.getInt("sus.deep-y", 10);
        shallowY = cfg.getInt("sus.shallow-y", 30);
        deepTripThreshold = cfg.getInt("sus.deep-trip-threshold", 2);
        deepLogoutWindowSec = cfg.getInt("sus.deep-logout-window-seconds", 20);
        continuousMiningSec = cfg.getInt("sus.continuous-mining-seconds", 180);
        idleResetSec = cfg.getInt("sus.mining-idle-reset-seconds", 15);
        trackCreative = cfg.getBoolean("sus.track-creative", false);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        if (!trackCreative && p.getGameMode() == GameMode.CREATIVE) return;

        UUID id = p.getUniqueId();
        MiningState st = states.computeIfAbsent(id, k -> new MiningState());
        long now = System.currentTimeMillis();

        if (st.lastBreakAt > 0 && (now - st.lastBreakAt) > (idleResetSec * 1000L)) {
            st.miningStartAt = now;
            st.deepTrips = 0;
            st.inDeep = false;
        } else if (st.miningStartAt == 0) {
            st.miningStartAt = now;
        }

        st.lastBreakAt = now;

        if (!suspectMgr.isSuspected(id) && (now - st.miningStartAt) >= (continuousMiningSec * 1000L)) {
            suspectMgr.mark(p, SuspectReason.FINDING_BASES, "long mining");
        }

        int y = e.getBlock().getY();
        if (y <= deepY) {
            st.lastDeepAt = now;
            if (!st.inDeep) {
                st.inDeep = true;
                st.deepTrips++;
                if (st.deepTrips >= deepTripThreshold && !suspectMgr.isSuspected(id)) {
                    suspectMgr.mark(p, SuspectReason.FINDING_BASES, "multi down");
                }
            }
        } else if (y >= shallowY) {
            st.inDeep = false;
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        MiningState st = states.remove(id);
        long now = System.currentTimeMillis();
        if (st != null && st.lastDeepAt > 0 && now - st.lastDeepAt <= deepLogoutWindowSec * 1000L) {
            recentDeepLogout.put(id, now);
        } else {
            recentDeepLogout.remove(id);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        Long t = recentDeepLogout.get(id);
        if (t == null) return;

        if (System.currentTimeMillis() - t <= deepLogoutWindowSec * 1000L && !suspectMgr.isSuspected(id)) {
            suspectMgr.mark(e.getPlayer(), SuspectReason.FINDING_BASES, "relog method");
        }
        recentDeepLogout.remove(id);
    }

    private static class MiningState {
        long lastBreakAt;
        long miningStartAt;
        long lastDeepAt;
        int deepTrips;
        boolean inDeep;
    }
}
