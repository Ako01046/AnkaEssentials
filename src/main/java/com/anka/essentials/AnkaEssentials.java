package tr.anka;

import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.configuration.file.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.*;
import java.util.*;

public class AnkaEssentials extends JavaPlugin implements CommandExecutor, TabCompleter, Listener {

    private final Map<UUID, UUID> tpaIstek = new HashMap<>(), sonMesaj = new HashMap<>();
    private final Map<UUID, Boolean> tpaHere = new HashMap<>();
    private final Map<UUID, Location> sonKonum = new HashMap<>();
    private final Set<UUID> godMod = new HashSet<>(), vanishMod = new HashSet<>(), freezeMod = new HashSet<>();
    private boolean sohbetKilitli = false;
    private File dataFile;
    private FileConfiguration dataCfg, msgCfg;

    private final List<String> tumKomutlar = List.of(
        "anka", "spawn", "setspawn", "warp", "setwarp", "delwarp", "warps",
        "home", "sethome", "delhome", "homes", "tpa", "tpaccept", "tpdeny", "tpahere",
        "tp", "tphere", "top", "back", "rtp", "fly", "gm", "heal", "feed", "god",
        "speed", "nick", "hat", "repair", "trash", "workbench", "anvil", "enderchest",
        "invsee", "vanish", "freeze", "clearchat", "mutechat", "kick", "sudo",
        "day", "night", "sun", "rain", "broadcast", "msg", "r", "ping"
    );

    @Override
    public void onEnable() {
        saveDefaultConfig();
        dosyaYukle();
        for (String cmd : tumKomutlar) {
            PluginCommand pc = getCommand(cmd);
            if (pc != null) { pc.setExecutor(this); pc.setTabCompleter(this); }
        }
        Bukkit.getPluginManager().registerEvents(this, this);
    }

    private void dosyaYukle() {
        dataFile = new File(getDataFolder(), "veriler.yml");
        dataCfg = dataFile.exists() ? YamlConfiguration.loadConfiguration(dataFile) : new YamlConfiguration();
        File msgFile = new File(getDataFolder(), "mesajlar.yml");
        if (!msgFile.exists()) {
            msgCfg = new YamlConfiguration();
            msgCfg.set("prefix", "§8[§6AnkaEssentials§8] ");
            msgCfg.set("giris-mesaji", "§a+ §7%oyuncu% sunucuya katildi!");
            msgCfg.set("cikis-mesaji", "§c- §7%oyuncu% sunucudan ayrildi!");
            try { msgCfg.save(msgFile); } catch (IOException ignored) {}
        }
        msgCfg = YamlConfiguration.loadConfiguration(msgFile);
    }

    private void veriKaydet() {
        try { dataCfg.save(dataFile); } catch (IOException ignored) {}
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String... args) {
        List<String> argList = Arrays.asList(args);
        List<String> liste = new ArrayList<>();
        String c = cmd.getName().toLowerCase();

        if (argList.size() == 1) {
            if (c.equals("anka") && sender.isOp()) liste.add("reload");
            else if (c.equals("gm")) liste.addAll(List.of("0", "1", "2", "3", "survival", "creative", "adventure", "spectator"));
            else if (c.equals("speed")) liste.addAll(List.of("1", "2", "3", "5", "10"));
            else if (List.of("warp", "delwarp").contains(c) && dataCfg.contains("warps")) {
                liste.addAll(dataCfg.getConfigurationSection("warps").getKeys(false));
            } else if (List.of("home", "delhome").contains(c) && sender instanceof Player p && dataCfg.contains("homes." + p.getUniqueId())) {
                liste.addAll(dataCfg.getConfigurationSection("homes." + p.getUniqueId()).getKeys(false));
            } else if (List.of("tpa", "tpahere", "tp", "tphere", "fly", "heal", "feed", "god", "invsee", "vanish", "freeze", "kick", "sudo", "msg").contains(c)) {
                for (Player pl : Bukkit.getOnlinePlayers()) liste.add(pl.getName());
            }
        } else if (argList.size() == 2 && c.equals("tp") && sender.isOp()) {
            for (Player pl : Bukkit.getOnlinePlayers()) liste.add(pl.getName());
        }
        String son = argList.get(argList.size() - 1).toLowerCase();
        return liste.stream().filter(s -> s.toLowerCase().startsWith(son)).toList();
    }
    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String... args) {
        if (!(sender instanceof Player p)) return true;
        List<String> a = Arrays.asList(args);
        String c = cmd.getName().toLowerCase();
        String prf = msgCfg.getString("prefix", "§8[§6AnkaEssentials§8] ");

        if (c.equals("anka") && p.isOp() && !a.isEmpty() && a.get(0).equalsIgnoreCase("reload")) {
            dosyaYukle(); p.sendMessage(prf + "§aAyarlar yenilendi!"); return true;
        }
        if (c.equals("setspawn") && p.isOp()) {
            dataCfg.set("spawn", p.getLocation()); veriKaydet(); p.sendMessage(prf + "§aSpawn ayarlandi!"); return true;
        }
        if (c.equals("spawn")) {
            Location loc = dataCfg.getLocation("spawn");
            if (loc != null) { sonKonum.put(p.getUniqueId(), p.getLocation()); p.teleport(loc); p.sendMessage(prf + "§aSpawna isinlandin!"); }
            else p.sendMessage(prf + "§cSpawn henuz ayarlanmamis!");
            return true;
        }
        if (c.equals("setwarp") && p.isOp() && !a.isEmpty()) {
            dataCfg.set("warps." + a.get(0).toLowerCase(), p.getLocation()); veriKaydet();
            p.sendMessage(prf + "§aWarp olusturuldu: §e" + a.get(0)); return true;
        }
        if (c.equals("delwarp") && p.isOp() && !a.isEmpty()) {
            dataCfg.set("warps." + a.get(0).toLowerCase(), null); veriKaydet();
            p.sendMessage(prf + "§cWarp silindi: §e" + a.get(0)); return true;
        }
        if (c.equals("warps")) {
            if (!dataCfg.contains("warps")) { p.sendMessage(prf + "§cHic warp yok!"); return true; }
            p.sendMessage(prf + "§eWarplar: §f" + String.join(", ", dataCfg.getConfigurationSection("warps").getKeys(false)));
            return true;
        }
        if (c.equals("warp") && !a.isEmpty()) {
            Location loc = dataCfg.getLocation("warps." + a.get(0).toLowerCase());
            if (loc != null) { sonKonum.put(p.getUniqueId(), p.getLocation()); p.teleport(loc); p.sendMessage(prf + "§aWarp'a isinlandin: §e" + a.get(0)); }
            else p.sendMessage(prf + "§cBoyle bir warp bulunamadi!");
            return true;
        }
        if (c.equals("sethome")) {
            String ad = a.isEmpty() ? "ev" : a.get(0).toLowerCase();
            dataCfg.set("homes." + p.getUniqueId() + "." + ad, p.getLocation()); veriKaydet();
            p.sendMessage(prf + "§aEv kaydedildi: §e" + ad); return true;
        }
        if (c.equals("delhome")) {
            String ad = a.isEmpty() ? "ev" : a.get(0).toLowerCase();
            dataCfg.set("homes." + p.getUniqueId() + "." + ad, null); veriKaydet();
            p.sendMessage(prf + "§cEv silindi: §e" + ad); return true;
        }
        if (c.equals("homes")) {
            if (!dataCfg.contains("homes." + p.getUniqueId())) { p.sendMessage(prf + "§cKayitli evin yok!"); return true; }
            p.sendMessage(prf + "§eEvlerin: §f" + String.join(", ", dataCfg.getConfigurationSection("homes." + p.getUniqueId()).getKeys(false)));
            return true;
        }
        if (c.equals("home")) {
            String ad = a.isEmpty() ? "ev" : a.get(0).toLowerCase();
            Location loc = dataCfg.getLocation("homes." + p.getUniqueId() + "." + ad);
            if (loc != null) { sonKonum.put(p.getUniqueId(), p.getLocation()); p.teleport(loc); p.sendMessage(prf + "§aEvine isinlandin: §e" + ad); }
            else p.sendMessage(prf + "§cEv bulunamadi!");
            return true;
        }
        if ((c.equals("tpa") || c.equals("tpahere")) && !a.isEmpty()) {
            Player h = Bukkit.getPlayer(a.get(0));
            if (h == null || h == p) { p.sendMessage(prf + "§cOyuncu bulunamadi!"); return true; }
            tpaIstek.put(h.getUniqueId(), p.getUniqueId());
            tpaHere.put(h.getUniqueId(), c.equals("tpahere"));
            p.sendMessage(prf + "§e" + h.getName() + " §aadli oyuncuya isinlanma istegi gonderildi!");
            h.sendMessage(prf + "§e" + p.getName() + (c.equals("tpahere") ? " §aseni yanina cagiriyor!" : " §ayanina isinlanmak istiyor!") + " §7(/tpaccept veya /tpdeny)");
            return true;
        }
        if (c.equals("tpaccept")) {
            UUID gId = tpaIstek.remove(p.getUniqueId());
            Player g = gId != null ? Bukkit.getPlayer(gId) : null;
            if (g == null) { p.sendMessage(prf + "§cBekleyen istek yok!"); return true; }
            if (tpaHere.getOrDefault(p.getUniqueId(), false)) { sonKonum.put(p.getUniqueId(), p.getLocation()); p.teleport(g.getLocation()); }
            else { sonKonum.put(g.getUniqueId(), g.getLocation()); g.teleport(p.getLocation()); }
            p.sendMessage(prf + "§aIstek kabul edildi!"); g.sendMessage(prf + "§aIstegin kabul edildi!");
            return true;
        }
        if (c.equals("tpdeny")) {
            if (tpaIstek.remove(p.getUniqueId()) != null) p.sendMessage(prf + "§cIstek reddedildi.");
            else p.sendMessage(prf + "§cBekleyen istek yok!");
            return true;
        }
        if (c.equals("back")) {
            Location loc = sonKonum.get(p.getUniqueId());
            if (loc != null) { sonKonum.put(p.getUniqueId(), p.getLocation()); p.teleport(loc); p.sendMessage(prf + "§aOnceki konumuna dondun!"); }
            else p.sendMessage(prf + "§cOnceki konum bulunamadi!");
            return true;
        }
        if (c.equals("top")) {
            sonKonum.put(p.getUniqueId(), p.getLocation());
            Location top = p.getWorld().getHighestBlockAt(p.getLocation()).getLocation().add(0.5, 1, 0.5);
            p.teleport(top); p.sendMessage(prf + "§aEn ust noktaya isinlandin!"); return true;
        }
        if (c.equals("rtp")) {
            Random r = new Random();
            int x = p.getLocation().getBlockX() + r.nextInt(2000) - 1000;
            int z = p.getLocation().getBlockZ() + r.nextInt(2000) - 1000;
            Location rtpLoc = p.getWorld().getHighestBlockAt(x, z).getLocation().add(0.5, 1, 0.5);
            sonKonum.put(p.getUniqueId(), p.getLocation()); p.teleport(rtpLoc);
            p.sendMessage(prf + "§aRastgele bir bolgeye isinlandin!"); return true;
        }
        if (c.equals("workbench")) { p.openWorkbench(null, true); return true; }
        if (c.equals("anvil")) { p.openInventory(Bukkit.createInventory(p, org.bukkit.event.inventory.InventoryType.ANVIL)); return true; }
        if (c.equals("enderchest")) { p.openInventory(p.getEnderChest()); return true; }
        if (c.equals("trash")) { p.openInventory(Bukkit.createInventory(null, 27, "§8Cop Kutusu")); return true; }
        if (c.equals("ping")) { p.sendMessage(prf + "§ePingin: §a" + p.getPing() + " ms"); return true; }
        if (c.equals("msg") && a.size() >= 2) {
            Player h = Bukkit.getPlayer(a.get(0));
            if (h == null) { p.sendMessage(prf + "§cOyuncu bulunamadi!"); return true; }
            String m = String.join(" ", a.subList(1, a.size()));
            p.sendMessage("§8[§6Ben §7-> §e" + h.getName() + "§8] §f" + m);
            h.sendMessage("§8[§e" + p.getName() + " §7-> §6Ben§8] §f" + m);
            sonMesaj.put(p.getUniqueId(), h.getUniqueId()); sonMesaj.put(h.getUniqueId(), p.getUniqueId());
            return true;
        }
        if (c.equals("r") && !a.isEmpty()) {
            UUID hId = sonMesaj.get(p.getUniqueId());
            Player h = hId != null ? Bukkit.getPlayer(hId) : null;
            if (h == null) { p.sendMessage(prf + "§cYanit verilecek kimse yok!"); return true; }
            String m = String.join(" ", a);
            p.sendMessage("§8[§6Ben §7-> §e" + h.getName() + "§8] §f" + m);
            h.sendMessage("§8[§e" + p.getName() + " §7-> §6Ben§8] §f" + m);
            return true;
        }

        if (!p.isOp()) { p.sendMessage(prf + "§cBu komutu sadece OP yetkililer kullanabilir!"); return true; }

        if (c.equals("tp") && !a.isEmpty()) {
            Player h = Bukkit.getPlayer(a.get(0));
            if (h != null) { sonKonum.put(p.getUniqueId(), p.getLocation()); p.teleport(h); p.sendMessage(prf + "§aIsinlandin: §e" + h.getName()); }
        } else if (c.equals("tphere") && !a.isEmpty()) {
            Player h = Bukkit.getPlayer(a.get(0));
            if (h != null) { sonKonum.put(h.getUniqueId(), h.getLocation()); h.teleport(p); p.sendMessage(prf + "§e" + h.getName() + " §ayanina cekildi!"); }
        } else if (c.equals("fly")) {
            Player h = (!a.isEmpty() && Bukkit.getPlayer(a.get(0)) != null) ? Bukkit.getPlayer(a.get(0)) : p;
            h.setAllowFlight(!h.getAllowFlight()); h.sendMessage(prf + "§eUcus modu: " + (h.getAllowFlight() ? "§aAcik" : "§cKapali"));
        } else if (c.equals("gm") && !a.isEmpty()) {
            GameMode gm = switch (a.get(0).toLowerCase()) {
                case "1", "creative" -> GameMode.CREATIVE;
                case "2", "adventure" -> GameMode.ADVENTURE;
                case "3", "spectator" -> GameMode.SPECTATOR;
                default -> GameMode.SURVIVAL;
            };
            p.setGameMode(gm); p.sendMessage(prf + "§aOyun modu: §e" + gm.name());
        } else if (c.equals("heal")) {
            Player h = (!a.isEmpty() && Bukkit.getPlayer(a.get(0)) != null) ? Bukkit.getPlayer(a.get(0)) : p;
            h.setHealth(20); h.setFoodLevel(20); h.setFireTicks(0); h.sendMessage(prf + "§aCanin ve acligin yenilendi!");
        } else if (c.equals("feed")) {
            Player h = (!a.isEmpty() && Bukkit.getPlayer(a.get(0)) != null) ? Bukkit.getPlayer(a.get(0)) : p;
            h.setFoodLevel(20); h.sendMessage(prf + "§aAcligin giderildi!");
        } else if (c.equals("god")) {
            Player h = (!a.isEmpty() && Bukkit.getPlayer(a.get(0)) != null) ? Bukkit.getPlayer(a.get(0)) : p;
            if (godMod.contains(h.getUniqueId())) godMod.remove(h.getUniqueId()); else godMod.add(h.getUniqueId());
            h.sendMessage(prf + "§eOlumsuzluk: " + (godMod.contains(h.getUniqueId()) ? "§aAcik" : "§cKapali"));
        } else if (c.equals("speed") && !a.isEmpty()) {
            float spd = Math.min(10f, Math.max(1f, Float.parseFloat(a.get(0)))) / 10f;
            if (p.isFlying()) p.setFlySpeed(spd); else p.setWalkSpeed(spd);
            p.sendMessage(prf + "§aHiz ayarlandi: §e" + a.get(0));
        }
        else if (c.equals("nick") && !a.isEmpty()) {
            String ad = a.get(0).replace("&", "§");
            p.setDisplayName(ad); p.setPlayerListName(ad); p.sendMessage(prf + "§aYeni takma adin: " + ad);
        } else if (c.equals("hat")) {
            ItemStack el = p.getInventory().getItemInMainHand();
            if (el.getType() != Material.AIR) {
                ItemStack kask = p.getInventory().getHelmet();
                p.getInventory().setHelmet(el); p.getInventory().setItemInMainHand(kask);
                p.sendMessage(prf + "§aElindeki esya kafana takildi!");
            }
        } else if (c.equals("repair")) {
            ItemStack el = p.getInventory().getItemInMainHand();
            if (el.getItemMeta() instanceof org.bukkit.inventory.meta.Damageable d) {
                d.setDamage(0); el.setItemMeta(d); p.sendMessage(prf + "§aEsya tamir edildi!");
            }
        } else if (c.equals("invsee") && !a.isEmpty()) {
            Player h = Bukkit.getPlayer(a.get(0));
            if (h != null) p.openInventory(h.getInventory());
        } else if (c.equals("vanish")) {
            if (vanishMod.contains(p.getUniqueId())) {
                vanishMod.remove(p.getUniqueId());
                for (Player pl : Bukkit.getOnlinePlayers()) pl.showPlayer(this, p);
                p.sendMessage(prf + "§eGorunmezlik: §cKapali");
            } else {
                vanishMod.add(p.getUniqueId());
                for (Player pl : Bukkit.getOnlinePlayers()) if (!pl.isOp()) pl.hidePlayer(this, p);
                p.sendMessage(prf + "§eGorunmezlik: §aAcik");
            }
        } else if (c.equals("freeze") && !a.isEmpty()) {
            Player h = Bukkit.getPlayer(a.get(0));
            if (h != null) {
                if (freezeMod.contains(h.getUniqueId())) { freezeMod.remove(h.getUniqueId()); p.sendMessage(prf + "§aOyuncu cozuldu!"); }
                else { freezeMod.add(h.getUniqueId()); p.sendMessage(prf + "§cOyuncu donduruldu!"); }
            }
        } else if (c.equals("clearchat")) {
            for (int i = 0; i < 100; i++) Bukkit.broadcastMessage(" ");
            Bukkit.broadcastMessage(prf + "§eSohbet §a" + p.getName() + " §etarafindan temizlendi!");
        } else if (c.equals("mutechat")) {
            sohbetKilitli = !sohbetKilitli;
            Bukkit.broadcastMessage(prf + (sohbetKilitli ? "§cSohbet kilitlendi!" : "§aSohbet acildi!"));
        } else if (c.equals("kick") && !a.isEmpty()) {
            Player h = Bukkit.getPlayer(a.get(0));
            if (h != null) h.kickPlayer(a.size() > 1 ? String.join(" ", a.subList(1, a.size())) : "Sunucudan atildin!");
        } else if (c.equals("sudo") && a.size() >= 2) {
            Player h = Bukkit.getPlayer(a.get(0));
            if (h != null) h.chat(String.join(" ", a.subList(1, a.size())));
        } else if (c.equals("day")) { p.getWorld().setTime(1000); p.sendMessage(prf + "§aSaat gunduz yapildi!"); }
        else if (c.equals("night")) { p.getWorld().setTime(13000); p.sendMessage(prf + "§aSaat gece yapildi!"); }
        else if (c.equals("sun")) { p.getWorld().setStorm(false); p.sendMessage(prf + "§aHava gunesli yapildi!"); }
        else if (c.equals("rain")) { p.getWorld().setStorm(true); p.sendMessage(prf + "§aHava yagmurlu yapildi!"); }
        else if (c.equals("broadcast") && !a.isEmpty()) {
            Bukkit.broadcastMessage("§8[§c§lDUYURU§8] §e" + String.join(" ", a).replace("&", "§"));
        }
        return true;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        String m = msgCfg.getString("giris-mesaji", "§a+ §7%oyuncu% sunucuya katildi!");
        e.setJoinMessage(m.replace("%oyuncu%", e.getPlayer().getName()));
        for (UUID u : vanishMod) { Player vp = Bukkit.getPlayer(u); if (vp != null && !e.getPlayer().isOp()) e.getPlayer().hidePlayer(this, vp); }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        String m = msgCfg.getString("cikis-mesaji", "§c- §7%oyuncu% sunucudan ayrildi!");
        e.setQuitMessage(m.replace("%oyuncu%", e.getPlayer().getName()));
    }

    @EventHandler
    public void onDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p && godMod.contains(p.getUniqueId())) e.setCancelled(true);
    }

    @EventHandler
    public void onMove(PlayerMoveEvent e) {
        if (freezeMod.contains(e.getPlayer().getUniqueId())) e.setCancelled(true);
    }

    @EventHandler
    public void onChat(AsyncPlayerChatEvent e) {
        if (sohbetKilitli && !e.getPlayer().isOp()) {
            e.setCancelled(true);
            e.getPlayer().sendMessage("§cSohbet su anda kilitli!");
        }
    }
}
