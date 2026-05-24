package org.zakjava.donutSus.listener;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.zakjava.donutSus.gui.SusGui;
import org.zakjava.donutSus.spectate.SpectateTracker;
import org.zakjava.donutSus.suspect.SuspectManager;

import java.util.UUID;

public class SusGuiListener implements Listener {

    private final JavaPlugin plugin;
    private final SusGui gui;
    private final SpectateTracker spectate;
    private final SuspectManager suspectMgr;

    public SusGuiListener(JavaPlugin plugin, SusGui gui, SpectateTracker spectate, SuspectManager suspectMgr) {
        this.plugin = plugin;
        this.gui = gui;
        this.spectate = spectate;
        this.suspectMgr = suspectMgr;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!gui.isSusView(e.getView())) return;
        e.setCancelled(true);

        if (!(e.getWhoClicked() instanceof Player)) return;
        Player p = (Player) e.getWhoClicked();
        ClickType click = e.getClick();

        ItemStack item = e.getCurrentItem();
        UUID targetId = gui.getUuidFromItem(item);
        if (targetId == null) return;

        if (click == ClickType.RIGHT || click == ClickType.SHIFT_RIGHT) {
            if (suspectMgr.remove(targetId)) {
                e.getInventory().setItem(e.getSlot(), null);
                p.sendMessage(ChatColor.GRAY + "Removed from records.");
            }
            return;
        }

        if (click != ClickType.LEFT) return;

        Player target = Bukkit.getPlayer(targetId);
        if (target == null || !target.isOnline()) {
            p.sendMessage(ChatColor.RED + "They're not online.");
            return;
        }

        target.getScheduler().run(plugin, t -> {
            if (!target.isOnline()) return;
            org.bukkit.Location loc = target.getLocation().clone();
            p.getScheduler().run(plugin, s -> {
                if (!p.isOnline()) return;
                p.setGameMode(GameMode.SPECTATOR);
                p.teleport(loc);
                spectate.start(p, target.getUniqueId(), loc);
                p.closeInventory();
            }, () -> {});
        }, () -> {});
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (!gui.isSusView(e.getView())) return;
        e.setCancelled(true);
    }
}
