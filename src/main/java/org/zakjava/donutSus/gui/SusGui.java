package org.zakjava.donutSus.gui;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.InventoryView;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.zakjava.donutSus.suspect.SuspectEntry;
import org.zakjava.donutSus.suspect.SuspectManager;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class SusGui {

    private final SuspectManager suspectMgr;
    private final String title;
    private final NamespacedKey headKey;

    public SusGui(JavaPlugin plugin, SuspectManager suspectMgr) {
        this.suspectMgr = suspectMgr;
        String raw = plugin.getConfig().getString("sus.gui-title", "sus");
        this.title = ChatColor.translateAlternateColorCodes('&', raw);
        this.headKey = new NamespacedKey(plugin, "sus_uuid");
    }

    public void open(Player viewer) {
        Collection<SuspectEntry> list = suspectMgr.getAll();
        int invSize = 54;
        Inventory inv = Bukkit.createInventory(null, invSize, title);

        int i = 0;
        for (SuspectEntry e : list) {
            if (i >= invSize) break;
            inv.setItem(i++, makeHead(e));
        }

        viewer.openInventory(inv);
    }

    private ItemStack makeHead(SuspectEntry entry) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD, 1);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        if (meta == null) return head;

        OfflinePlayer off = Bukkit.getOfflinePlayer(entry.getUuid());
        meta.setOwningPlayer(off);

        String name = off.getName();
        if (name == null || name.isBlank()) name = entry.getName();
        if (name == null) name = entry.getUuid().toString();

        meta.setDisplayName(ChatColor.YELLOW + name);
        meta.getPersistentDataContainer().set(headKey, PersistentDataType.STRING, entry.getUuid().toString());
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "Suspected of: " + ChatColor.DARK_PURPLE + entry.getReason().name());
        lore.add(ChatColor.DARK_GRAY + "Left click to view in spectator");
        lore.add(ChatColor.DARK_GRAY + "Right click to remove record");
        meta.setLore(lore);
        head.setItemMeta(meta);

        return head;
    }

    public boolean isSusView(InventoryView view) {
        return view != null && title.equals(view.getTitle());
    }

    public java.util.UUID getUuidFromItem(ItemStack item) {
        if (item == null || item.getType() != Material.PLAYER_HEAD) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        String raw = pdc.get(headKey, PersistentDataType.STRING);
        if (raw == null) return null;

        try {
            return java.util.UUID.fromString(raw);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
