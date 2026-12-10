package io.github.kdevarasetty7.hackclientdetector;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class HackClientDetector extends JavaPlugin implements Listener, PluginMessageListener {

    private final Map<UUID, String> brands = new ConcurrentHashMap<UUID, String>();
    private final Map<UUID, String> flagged = new ConcurrentHashMap<UUID, String>();
    private volatile List<String> flaggedBrands = new ArrayList<String>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadSettings();
        Bukkit.getPluginManager().registerEvents(this, this);
        getServer().getMessenger().registerIncomingPluginChannel(this, "MC|Brand", this);
        getLogger().info("EaglerHackClientSniffer enabled, watching "
                + flaggedBrands.size() + " brand keywords");
    }

    private void loadSettings() {
        reloadConfig();
        List<String> list = new ArrayList<String>();
        for (String s : getConfig().getStringList("flagged-brands")) {
            list.add(s.toLowerCase());
        }
        flaggedBrands = list;
    }

    @Override
    public void onPluginMessageReceived(String channel, final Player player, byte[] message) {
        final String brand = readBrand(message);
        brands.put(player.getUniqueId(), brand);
        getLogger().info(player.getName() + " -> brand='" + brand + "'");

        if (player.hasPermission("hackdetect.exempt")) return;

        final String match = findMatch(brand);
        if (match == null) return;

        flagged.put(player.getUniqueId(), brand);
        alertStaff(ChatColor.RED + "[HackDetect] " + ChatColor.YELLOW + player.getName()
                + ChatColor.RED + " is using a flagged client: " + ChatColor.WHITE + brand
                + ChatColor.DARK_GRAY + " (matched '" + match + "')");

        if (getConfig().getString("action", "alert").equalsIgnoreCase("kick")) {
            final String msg = ChatColor.translateAlternateColorCodes('&',
                    getConfig().getString("kick-message", "&cHacked clients are not allowed."));
            // kick on the main thread
            Bukkit.getScheduler().runTask(this, new Runnable() {
                public void run() {
                    if (player.isOnline()) player.kickPlayer(msg);
                }
            });
        }
    }

    private String findMatch(String brand) {
        String b = brand.toLowerCase();
        for (String keyword : flaggedBrands) {
            if (!keyword.isEmpty() && b.contains(keyword)) return keyword;
        }
        return null;
    }

    private void alertStaff(String message) {
        for (Player staff : Bukkit.getOnlinePlayers()) {
            if (staff.hasPermission("hackdetect.use")) staff.sendMessage(message);
        }
    }

    // Brand is a Minecraft string: VarInt length + UTF-8 bytes
    private String readBrand(byte[] data) {
        int i = 0, length = 0, shift = 0;
        while (i < data.length) {
            byte b = data[i++];
            length |= (b & 0x7F) << shift;
            if ((b & 0x80) == 0) break;
            shift += 7;
        }
        if (length <= 0 || i + length > data.length) {
            return new String(data, StandardCharsets.UTF_8).trim();
        }
        return new String(data, i, length, StandardCharsets.UTF_8);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        brands.remove(e.getPlayer().getUniqueId());
        flagged.remove(e.getPlayer().getUniqueId());
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(ChatColor.RED + "Usage: /hacks <list|check <player>|reload>");
            return true;
        }

        if (args[0].equalsIgnoreCase("reload")) {
            loadSettings();
            sender.sendMessage(ChatColor.GREEN + "Config reloaded. Watching "
                    + flaggedBrands.size() + " brand keywords.");
            return true;
        }

        if (args[0].equalsIgnoreCase("list")) {
            sender.sendMessage(ChatColor.GOLD + "--- Flagged players ---");
            boolean any = false;
            for (Player p : Bukkit.getOnlinePlayers()) {
                String brand = flagged.get(p.getUniqueId());
                if (brand != null) {
                    any = true;
                    sender.sendMessage(ChatColor.YELLOW + p.getName() + ChatColor.GRAY + ": "
                            + ChatColor.RED + brand);
                }
            }
            if (!any) sender.sendMessage(ChatColor.GREEN + "Nobody is flagged right now.");
            return true;
        }

        if (args[0].equalsIgnoreCase("check") && args.length > 1) {
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Player not found.");
                return true;
            }
            String brand = brands.get(target.getUniqueId());
            if (brand == null) brand = "unknown";
            boolean isFlagged = flagged.containsKey(target.getUniqueId());
            sender.sendMessage(ChatColor.YELLOW + target.getName() + ChatColor.GRAY + " brand: "
                    + ChatColor.WHITE + brand + ChatColor.GRAY + " | flagged: "
                    + (isFlagged ? ChatColor.RED + "YES" : ChatColor.GREEN + "no"));
            return true;
        }

        sender.sendMessage(ChatColor.RED + "Usage: /hacks <list|check <player>|reload>");
        return true;
    }
}
