package org.zakjava.donutSus;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.zakjava.donutSus.command.SusCommand;
import org.zakjava.donutSus.gui.SusGui;
import org.zakjava.donutSus.listener.MiningListener;
import org.zakjava.donutSus.listener.SpectateRestrictionListener;
import org.zakjava.donutSus.listener.SusGuiListener;
import org.zakjava.donutSus.spectate.SpectateTracker;
import org.zakjava.donutSus.suspect.SuspectManager;
import org.zakjava.donutSus.suspect.SuspectStore;

public final class DonutSus extends JavaPlugin {

    private SuspectManager suspectMgr;
    private SuspectStore store;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        store = new SuspectStore(this);
        suspectMgr = new SuspectManager(this, store);
        SusGui gui = new SusGui(this, suspectMgr);
        SpectateTracker spectate = new SpectateTracker();

        getServer().getPluginManager().registerEvents(new MiningListener(this, suspectMgr), this);
        getServer().getPluginManager().registerEvents(new SusGuiListener(this, gui, spectate, suspectMgr), this);
        getServer().getPluginManager().registerEvents(new SpectateRestrictionListener(this, spectate), this);

        PluginCommand cmd = getCommand("sus");
        if (cmd != null) {
            cmd.setExecutor(new SusCommand(gui));
        } else {
            getLogger().warning("sus command missing in plugin.yml");
        }

        store.loadAsync(suspectMgr::applyLoaded);
    }

    @Override
    public void onDisable() {
        if (store != null && suspectMgr != null) {
            store.saveNow(suspectMgr.snapshot());
        }
    }
}
