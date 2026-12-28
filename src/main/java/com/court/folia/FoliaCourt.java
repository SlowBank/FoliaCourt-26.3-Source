package com.court.folia;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.List;

public class FoliaCourt extends JavaPlugin implements CommandExecutor, TabCompleter {

    private Economy econ;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (getServer().getPluginManager().getPlugin("Vault") != null) {
            RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
            if (rsp != null) econ = rsp.getProvider();
        }
        var cmd = getCommand("court");
        if (cmd != null) {
            cmd.setExecutor(this);
            cmd.setTabCompleter(this);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(Component.text("Usage: /court <sue|list|setroom|summon|fine|close>", NamedTextColor.YELLOW));
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "sue" -> {
                if (!sender.hasPermission("court.use")) return noPerm(sender);
                if (args.length < 3) {
                    sender.sendMessage(Component.text("Usage: /court sue <player> <reason>", NamedTextColor.RED));
                    return true;
                }
                OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
                String reason = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
                int id = getConfig().getInt("next-id", 1);
                getConfig().set("next-id", id + 1);
                String path = "cases." + id;
                getConfig().set(path + ".plaintiff", sender.getName());
                getConfig().set(path + ".defendant", target.getName() != null ? target.getName() : args[1]);
                getConfig().set(path + ".defendant-uuid", target.getUniqueId().toString());
                getConfig().set(path + ".reason", reason);
                getConfig().set(path + ".status", "OPEN");
                saveConfig();

                Bukkit.broadcast(Component.text("[COURT] Case #" + id + ": ", NamedTextColor.GOLD)
                        .append(Component.text(sender.getName() + " is suing " + args[1] + " for: " + reason, NamedTextColor.WHITE)));
            }

            case "list" -> {
                ConfigurationSection sec = getConfig().getConfigurationSection("cases");
                if (sec == null || sec.getKeys(false).isEmpty()) {
                    sender.sendMessage(Component.text("No court cases on file.", NamedTextColor.GRAY));
                    return true;
                }
                sender.sendMessage(Component.text("=== Active Court Cases ===", NamedTextColor.GOLD));
                for (String key : sec.getKeys(false)) {
                    if ("OPEN".equals(sec.getString(key + ".status"))) {
                        sender.sendMessage(Component.text("#" + key + " | " + sec.getString(key + ".plaintiff")
                                + " vs " + sec.getString(key + ".defendant") + " — " + sec.getString(key + ".reason"), NamedTextColor.YELLOW));
                    }
                }
            }

            case "setroom" -> {
                if (!sender.hasPermission("court.judge") || !(sender instanceof Player p)) return noPerm(sender);
                getConfig().set("courtroom", p.getLocation());
                saveConfig();
                p.sendMessage(Component.text("Courtroom location saved!", NamedTextColor.GREEN));
            }

            case "summon" -> {
                if (!sender.hasPermission("court.judge")) return noPerm(sender);
                if (args.length < 2) {
                    sender.sendMessage(Component.text("Usage: /court summon <caseId>", NamedTextColor.RED));
                    return true;
                }
                Location room = getConfig().getLocation("courtroom");
                if (room == null) {
                    sender.sendMessage(Component.text("Set a courtroom first with /court setroom", NamedTextColor.RED));
                    return true;
                }
                String path = "cases." + args[1];
                if (!getConfig().contains(path)) {
                    sender.sendMessage(Component.text("Case not found.", NamedTextColor.RED));
                    return true;
                }
                teleportIfOnline(getConfig().getString(path + ".plaintiff"), room);
                teleportIfOnline(getConfig().getString(path + ".defendant"), room);
                if (sender instanceof Player judge) judge.teleportAsync(room);
                Bukkit.broadcast(Component.text("[COURT] Court is now in session for Case #" + args[1] + "!", NamedTextColor.GOLD));
            }

            case "fine" -> {
                if (!sender.hasPermission("court.judge")) return noPerm(sender);
                if (args.length < 3) {
                    sender.sendMessage(Component.text("Usage: /court fine <player> <amount>", NamedTextColor.RED));
                    return true;
                }
                if (econ == null) {
                    sender.sendMessage(Component.text("Vault economy not hooked!", NamedTextColor.RED));
                    return true;
                }
                OfflinePlayer guilty = Bukkit.getOfflinePlayer(args[1]);
                double amount;
                try {
                    amount = Double.parseDouble(args[2]);
                } catch (NumberFormatException e) {
                    sender.sendMessage(Component.text("Invalid fine amount.", NamedTextColor.RED));
                    return true;
                }
                econ.withdrawPlayer(guilty, amount);
                Bukkit.broadcast(Component.text("[COURT] Judge " + sender.getName() + " fined " + args[1] + " $" + amount + "!", NamedTextColor.RED));
            }

            case "close" -> {
                if (!sender.hasPermission("court.judge")) return noPerm(sender);
                if (args.length < 3) {
                    sender.sendMessage(Component.text("Usage: /court close <caseId> <verdict>", NamedTextColor.RED));
                    return true;
                }
                String path = "cases." + args[1];
                if (!getConfig().contains(path)) {
                    sender.sendMessage(Component.text("Case not found.", NamedTextColor.RED));
                    return true;
                }
                String verdict = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
                getConfig().set(path + ".status", "CLOSED");
                getConfig().set(path + ".verdict", verdict);
                saveConfig();
                Bukkit.broadcast(Component.text("[COURT] Case #" + args[1] + " CLOSED. Verdict: " + verdict, NamedTextColor.GREEN));
            }

            default -> sender.sendMessage(Component.text("Unknown subcommand.", NamedTextColor.RED));
        }
        return true;
    }

    private void teleportIfOnline(String name, Location loc) {
        if (name == null) return;
        Player p = Bukkit.getPlayerExact(name);
        if (p != null) p.teleportAsync(loc);
    }

    private boolean noPerm(CommandSender s) {
        s.sendMessage(Component.text("You don't have judge permissions.", NamedTextColor.RED));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return List.of("sue", "list", "setroom", "summon", "fine", "close");
        return null;
    }
}
