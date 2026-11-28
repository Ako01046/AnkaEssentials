package com.anka.essentials;

import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.StringUtil;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class AnkaEssentials extends JavaPlugin implements Listener {

    private File dataFile;
    private FileConfiguration data;
    private boolean chatLocked = false;
    private final Set<UUID> godMode = new HashSet<>();
    private final Set<UUID> vanished = new HashSet<>();
    private final Map<UUID, UUID> tpaRequests = new HashMap<>();
    private final Map<UUID, Location> lastLocations = new HashMap<>();
    private final Map<UUID, UUID> lastMessaged = new HashMap<>();

    @Override
    public void onEnable() {
        setupData();
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("AnkaEssentials (Full + TabCompleter) aktif edildi!");
    }

    private void setupData() {
        if (!getDataFolder().exists()) getDataFolder().mkdirs();
        dataFile = new File(getDataFolder(), "data.yml");
        if (!dataFile.exists()) {
            try { dataFile.createNewFile(); } catch (IOException ignored) {}
        }
        data = YamlConfiguration.loadConfiguration(dataFile);
    }

    private void saveData() {
        try { data.save(dataFile); } catch (IOException e) { e.printStackTrace(); }
    }

    private String msg(String text) {
        return ChatColor.translateAlternateColorCodes('&', "&6&lAnkaEssentials &8» &7" + text);
    }

    private double getBal(UUID uuid) { return data.getDouble("money." + uuid, 0.0); }
    private void setBal(UUID uuid, double val) { data.set("money." + uuid, Math.max(0, val)); saveData(); }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        String c = cmd.getName().toLowerCase();

        switch (c) {
            case "broadcast" -> {
                if (args.length == 0) { sender.sendMessage(msg("&cKullanım: /bc <mesaj>")); return true; }
                Bukkit.broadcastMessage(ChatColor.translateAlternateColorCodes('&', "\n&6&lDUYURU &8» &f" + String.join(" ", args) + "\n"));
                return true;
            }
            case "chatclear" -> {
                for (int i = 0; i < 100; i++) Bukkit.broadcastMessage(" ");
                Bukkit.broadcastMessage(msg("&aSohbet &e" + sender.getName() + " &atarafından temizlendi!"));
                return true;
            }
            case "chatlock" -> {
                chatLocked = !chatLocked;
                Bukkit.broadcastMessage(msg(chatLocked ? "&cSohbet kilitlendi!" : "&aSohbet kilidi açıldı!"));
                return true;
            }
            case "eco" -> {
                if (args.length < 3) { sender.sendMessage(msg("&cKullanım: /eco <give|take|set> <oyuncu> <miktar>")); return true; }
                Player t = Bukkit.getPlayer(args[1]);
                if (t == null) { sender.sendMessage(msg("&cOyuncu bulunamadı!")); return true; }
                try {
                    double amt = Double.parseDouble(args[2]);
                    double cur = getBal(t.getUniqueId());
                    switch (args[0].toLowerCase()) {
                        case "give" -> setBal(t.getUniqueId(), cur + amt);
                        case "take" -> setBal(t.getUniqueId(), cur - amt);
                        case "set" -> setBal(t.getUniqueId(), amt);
                    }
                    sender.sendMessage(msg("&e" + t.getName() + " &ayeni bakiyesi: &e" + getBal(t.getUniqueId()) + " TL"));
                } catch (NumberFormatException e) { sender.sendMessage(msg("&cGeçersiz miktar!")); }
                return true;
            }
        }
        if (!(sender instanceof Player p)) {
            sender.sendMessage(msg("&cBu komutu sadece oyuncular kullanabilir!"));
            return true;
        }

        switch (c) {
            case "fly" -> {
                p.setAllowFlight(!p.getAllowFlight());
                p.sendMessage(msg(p.getAllowFlight() ? "&aUçuş açıldı." : "&cUçuş kapatıldı."));
            }
            case "heal" -> {
                Player t = args.length > 0 ? Bukkit.getPlayer(args[0]) : p;
                if (t == null) { p.sendMessage(msg("&cOyuncu bulunamadı!")); return true; }
                t.setHealth(20.0); t.setFoodLevel(20); t.setFireTicks(0);
                t.sendMessage(msg("&aCanın yenilendi!"));
            }
            case "feed" -> {
                p.setFoodLevel(20); p.setSaturation(20f);
                p.sendMessage(msg("&aAçlığın giderildi!"));
            }
            case "gm" -> {
                if (args.length == 0) { p.sendMessage(msg("&cKullanım: /gm <0|1|2|3>")); return true; }
                GameMode gm = switch (args[0].toLowerCase()) {
                    case "0", "s", "survival" -> GameMode.SURVIVAL;
                    case "1", "c", "creative" -> GameMode.CREATIVE;
                    case "2", "a", "adventure" -> GameMode.ADVENTURE;
                    case "3", "sp", "spectator" -> GameMode.SPECTATOR;
                    default -> null;
                };
                if (gm == null) { p.sendMessage(msg("&cGeçersiz mod!")); return true; }
                p.setGameMode(gm);
                p.sendMessage(msg("&aOyun modun: &e" + gm.name()));
            }
            case "god" -> {
                if (godMode.remove(p.getUniqueId())) p.sendMessage(msg("&cÖlümsüzlük kapatıldı."));
                else { godMode.add(p.getUniqueId()); p.sendMessage(msg("&aÖlümsüzlük açıldı.")); }
            }
            case "repair" -> {
                ItemStack item = p.getInventory().getItemInMainHand();
                if (item.getType() == Material.AIR || !(item.getItemMeta() instanceof Damageable dmg)) {
                    p.sendMessage(msg("&cElinde tamir edilebilir eşya yok!")); return true;
                }
                dmg.setDamage(0); item.setItemMeta(dmg);
                p.sendMessage(msg("&aEşya tamir edildi!"));
            }
            case "clear" -> { p.getInventory().clear(); p.sendMessage(msg("&eEnvanter temizlendi.")); }
            case "speed" -> {
                if (args.length == 0) { p.sendMessage(msg("&cKullanım: /speed <1-10>")); return true; }
                try {
                    float val = Float.parseFloat(args[0]);
                    if (val < 1 || val > 10) throw new NumberFormatException();
                    if (p.isFlying()) p.setFlySpeed(val / 10f); else p.setWalkSpeed(val / 10f);
                    p.sendMessage(msg("&aHız ayarlandı: &e" + (int) val));
                } catch (NumberFormatException e) { p.sendMessage(msg("&c1-10 arası sayı gir!")); }
            }
            case "setspawn" -> { data.set("spawn", p.getLocation()); saveData(); p.sendMessage(msg("&aSpawn kaydedildi!")); }
            case "spawn" -> {
                Location loc = data.getLocation("spawn");
                if (loc == null) { p.sendMessage(msg("&cSpawn ayarlanmamış!")); return true; }
                lastLocations.put(p.getUniqueId(), p.getLocation());
                p.teleport(loc); p.sendMessage(msg("&aSpawna ışınlandın."));
            }
            case "tpa" -> {
                if (args.length == 0) { p.sendMessage(msg("&cKullanım: /tpa <oyuncu>")); return true; }
                Player t = Bukkit.getPlayer(args[0]);
                if (t == null || t.equals(p)) { p.sendMessage(msg("&cOyuncu bulunamadı!")); return true; }
                tpaRequests.put(t.getUniqueId(), p.getUniqueId());
                p.sendMessage(msg("&e" + t.getName() + " &aadlı oyuncuya istek gönderildi."));
                t.sendMessage(msg("&e" + p.getName() + " &asana ışınlanmak istiyor. &a/tpaccept &7veya &c/tpdeny"));
            }
            case "tpaccept" -> {
                UUID id = tpaRequests.remove(p.getUniqueId());
                Player req = id != null ? Bukkit.getPlayer(id) : null;
                if (req == null) { p.sendMessage(msg("&cBekleyen istek yok.")); return true; }
                lastLocations.put(req.getUniqueId(), req.getLocation());
                req.teleport(p.getLocation());
                req.sendMessage(msg("&aİsteğin kabul edildi!")); p.sendMessage(msg("&aKabul ettin."));
            }
            case "tpdeny" -> {
                UUID id = tpaRequests.remove(p.getUniqueId());
                if (id == null) { p.sendMessage(msg("&cBekleyen istek yok.")); return true; }
                Player req = Bukkit.getPlayer(id);
                if (req != null) req.sendMessage(msg("&cİsteğin reddedildi."));
                p.sendMessage(msg("&cReddettin."));
            }
            case "back" -> {
                Location last = lastLocations.get(p.getUniqueId());
                if (last == null) { p.sendMessage(msg("&cÖnceki konum yok.")); return true; }
                lastLocations.put(p.getUniqueId(), p.getLocation());
                p.teleport(last); p.sendMessage(msg("&aÖnceki konuma döndün."));
            }
            case "msg" -> {
                if (args.length < 2) { p.sendMessage(msg("&cKullanım: /msg <oyuncu> <mesaj>")); return true; }
                Player t = Bukkit.getPlayer(args[0]);
                if (t == null) { p.sendMessage(msg("&cOyuncu bulunamadı!")); return true; }
                sendPM(p, t, String.join(" ", Arrays.copyOfRange(args, 1, args.length)));
            }
            case "r" -> {
                UUID id = lastMessaged.get(p.getUniqueId());
                Player t = id != null ? Bukkit.getPlayer(id) : null;
                if (args.length == 0 || t == null) { p.sendMessage(msg("&cYanıtlanacak kişi yok.")); return true; }
                sendPM(p, t, String.join(" ", args));
            }
            case "invsee" -> {
                if (args.length == 0) return true;
                Player t = Bukkit.getPlayer(args[0]);
                if (t != null) p.openInventory(t.getInventory());
            }
            case "enderchest" -> p.openInventory(p.getEnderChest());
            case "setwarp" -> {
                if (args.length == 0) { p.sendMessage(msg("&cKullanım: /setwarp <isim>")); return true; }
                data.set("warps." + args[0].toLowerCase(), p.getLocation()); saveData();
                p.sendMessage(msg("&e" + args[0] + " &awarpi oluşturuldu!"));
            }
            case "delwarp" -> {
                if (args.length == 0 || !data.contains("warps." + args[0].toLowerCase())) { p.sendMessage(msg("&cWarp yok!")); return true; }
                data.set("warps." + args[0].toLowerCase(), null); saveData();
                p.sendMessage(msg("&cWarp silindi."));
            }
            case "warp" -> {
                if (args.length == 0) {
                    ConfigurationSection sec = data.getConfigurationSection("warps");
                    p.sendMessage(msg("&aWarplar: &e" + (sec == null || sec.getKeys(false).isEmpty() ? "Yok" : String.join(", ", sec.getKeys(false)))));
                    return true;
                }
                Location loc = data.getLocation("warps." + args[0].toLowerCase());
                if (loc == null) { p.sendMessage(msg("&cWarp bulunamadı!")); return true; }
                lastLocations.put(p.getUniqueId(), p.getLocation());
                p.teleport(loc); p.sendMessage(msg("&e" + args[0] + " &awarpa ışınlandın."));
            }
            case "sethome" -> {
                String name = args.length > 0 ? args[0].toLowerCase() : "ev";
                data.set("homes." + p.getUniqueId() + "." + name, p.getLocation()); saveData();
                p.sendMessage(msg("&e" + name + " &aevin kaydedildi!"));
            }
            case "delhome" -> {
                String name = args.length > 0 ? args[0].toLowerCase() : "ev";
                data.set("homes." + p.getUniqueId() + "." + name, null); saveData();
                p.sendMessage(msg("&cEv silindi."));
            }
            case "home" -> {
                String path = "homes." + p.getUniqueId();
                if (args.length == 0 && !data.contains(path + ".ev")) {
                    ConfigurationSection sec = data.getConfigurationSection(path);
                    p.sendMessage(msg("&aEvlerin: &e" + (sec == null || sec.getKeys(false).isEmpty() ? "Yok" : String.join(", ", sec.getKeys(false)))));
                    return true;
                }
                String name = args.length > 0 ? args[0].toLowerCase() : "ev";
                Location loc = data.getLocation(path + "." + name);
                if (loc == null) { p.sendMessage(msg("&cEv bulunamadı!")); return true; }
                lastLocations.put(p.getUniqueId(), p.getLocation());
                p.teleport(loc); p.sendMessage(msg("&e" + name + " &aevine ışınlandın."));
            }
            case "money" -> p.sendMessage(msg("&aBakiyen: &e" + getBal(p.getUniqueId()) + " TL"));
            case "pay" -> {
                if (args.length < 2) { p.sendMessage(msg("&cKullanım: /pay <oyuncu> <miktar>")); return true; }
                Player t = Bukkit.getPlayer(args[0]);
                if (t == null || t.equals(p)) { p.sendMessage(msg("&cOyuncu bulunamadı!")); return true; }
                try {
                    double amt = Double.parseDouble(args[1]);
                    if (amt <= 0 || getBal(p.getUniqueId()) < amt) { p.sendMessage(msg("&cYetersiz bakiye!")); return true; }
                    setBal(p.getUniqueId(), getBal(p.getUniqueId()) - amt);
                    setBal(t.getUniqueId(), getBal(t.getUniqueId()) + amt);
                    p.sendMessage(msg("&e" + t.getName() + " &aoyuncusuna &e" + amt + " TL &agönderdin."));
                    t.sendMessage(msg("&e" + p.getName() + " &asana &e" + amt + " TL &agönderdi!"));
                } catch (NumberFormatException e) { p.sendMessage(msg("&cGeçersiz miktar!")); }
            }
            case "day" -> { p.getWorld().setTime(1000); p.sendMessage(msg("&aGündüz yapıldı.")); }
            case "night" -> { p.getWorld().setTime(13000); p.sendMessage(msg("&aGece yapıldı.")); }
            case "sun" -> { p.getWorld().setStorm(false); p.getWorld().setThundering(false); p.sendMessage(msg("&aHava güneşli.")); }
            case "rain" -> { p.getWorld().setStorm(true); p.sendMessage(msg("&aYağmur başladı.")); }
            case "workbench" -> p.openWorkbench(null, true);
            case "trash" -> p.openInventory(Bukkit.createInventory(p, 27, ChatColor.DARK_GRAY + "Çöp Kutusu"));
            case "hat" -> {
                ItemStack hand = p.getInventory().getItemInMainHand();
                if (hand.getType() == Material.AIR) { p.sendMessage(msg("&cElinde eşya olmalı!")); return true; }
                ItemStack helm = p.getInventory().getHelmet();
                p.getInventory().setHelmet(hand); p.getInventory().setItemInMainHand(helm);
                p.sendMessage(msg("&aEşya kafana takıldı!"));
            }
            case "vanish" -> {
                if (vanished.remove(p.getUniqueId())) {
                    Bukkit.getOnlinePlayers().forEach(o -> o.showPlayer(this, p));
                    p.sendMessage(msg("&cGörünmezlik kapatıldı."));
                } else {
                    vanished.add(p.getUniqueId());
                    Bukkit.getOnlinePlayers().stream().filter(o -> !o.hasPermission("anka.vanish")).forEach(o -> o.hidePlayer(this, p));
                    p.sendMessage(msg("&aGörünmez oldun!"));
                }
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        String c = cmd.getName().toLowerCase();
        List<String> list = new ArrayList<>();

        if (args.length == 1) {
            switch (c) {
                case "gm" -> list.addAll(List.of("0", "1", "2", "3", "survival", "creative", "adventure", "spectator"));
                case "speed" -> list.addAll(List.of("1", "2", "5", "10"));
                case "eco" -> list.addAll(List.of("give", "take", "set"));
                case "warp", "delwarp" -> {
                    ConfigurationSection sec = data.getConfigurationSection("warps");
                    if (sec != null) list.addAll(sec.getKeys(false));
                }
                case "home", "delhome" -> {
                    if (sender instanceof Player p) {
                        ConfigurationSection sec = data.getConfigurationSection("homes." + p.getUniqueId());
                        if (sec != null) list.addAll(sec.getKeys(false));
                    }
                }
                case "heal", "tpa", "msg", "invsee", "pay", "money" ->
                    Bukkit.getOnlinePlayers().forEach(p -> list.add(p.getName()));
            }
        } else if (args.length == 2) {
            if (c.equals("eco")) Bukkit.getOnlinePlayers().forEach(p -> list.add(p.getName()));
            else if (c.equals("pay")) list.addAll(List.of("10", "50", "100", "500", "1000"));
        } else if (args.length == 3 && c.equals("eco")) {
            list.addAll(List.of("100", "500", "1000", "5000"));
        }

        return StringUtil.copyPartialMatches(args[args.length - 1], list, new ArrayList<>());
    }

    private void sendPM(Player s, Player t, String m) {
        s.sendMessage(ChatColor.translateAlternateColorCodes('&', "&8[&6Ben &8-> &e" + t.getName() + "&8] &f" + m));
        t.sendMessage(ChatColor.translateAlternateColorCodes('&', "&8[&e" + s.getName() + " &8-> &6Ben&8] &f" + m));
        lastMessaged.put(s.getUniqueId(), t.getUniqueId());
        lastMessaged.put(t.getUniqueId(), s.getUniqueId());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        e.setJoinMessage(ChatColor.translateAlternateColorCodes('&', "&8[&a+&8] &e" + e.getPlayer().getName()));
        for (UUID v : vanished) {
            Player vp = Bukkit.getPlayer(v);
            if (vp != null && !e.getPlayer().hasPermission("anka.vanish")) e.getPlayer().hidePlayer(this, vp);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        e.setQuitMessage(ChatColor.translateAlternateColorCodes('&', "&8[&c-&8] &e" + e.getPlayer().getName()));
    }

    @EventHandler
    public void onDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p && godMode.contains(p.getUniqueId())) e.setCancelled(true);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        lastLocations.put(e.getEntity().getUniqueId(), e.getEntity().getLocation());
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent e) {
        if (chatLocked && !e.getPlayer().hasPermission("anka.chatbypass")) {
            e.setCancelled(true);
            e.getPlayer().sendMessage(msg("&cSohbet şu anda kilitli!"));
        }
    }
}
