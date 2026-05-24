package org.zakjava.donutSus.command;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.zakjava.donutSus.gui.SusGui;

public class SusCommand implements CommandExecutor {

    private final SusGui gui;

    public SusCommand(SusGui gui) {
        this.gui = gui;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!sender.hasPermission("donutsus.sus")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to use this command.");
            return true;
        }

        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use GUI commands.");
            return true;
        }

        gui.open((Player) sender);
        return true;
    }
}
