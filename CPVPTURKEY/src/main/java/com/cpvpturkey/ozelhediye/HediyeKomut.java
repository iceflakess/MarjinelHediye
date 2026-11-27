package com.cpvpturkey.ozelhediye;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class HediyeKomut implements CommandExecutor {

    private final OzelHediye plugin;
    private final Set<UUID> bekleyenler = new HashSet<>();

    public HediyeKomut(OzelHediye plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player oyuncu)) {
            plugin.mesajGonder(sender, "sadece-oyuncu");
            return true;
        }

        UUID uuid = oyuncu.getUniqueId();
        if (!bekleyenler.add(uuid)) {
            return true;
        }

        long simdi = System.currentTimeMillis();
        long saat = plugin.getConfig().getLong("bekleme-saati", 24L);
        long beklemeMs = saat * 60L * 60L * 1000L;
        int miktar = plugin.getConfig().getInt("elmas-miktari", 1);

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                long sonAlim = plugin.getVeriDepo().sonAlimGetir(uuid);
                long gecen = simdi - sonAlim;

                if (sonAlim > 0 && gecen < beklemeMs) {
                    String kalanYazi = sureYaz(beklemeMs - gecen);
                    Bukkit.getScheduler().runTask(plugin, () -> {
                        bekleyenler.remove(uuid);
                        if (oyuncu.isOnline()) {
                            plugin.mesajGonder(oyuncu, "bekleme-suresi", "{sure}", kalanYazi);
                        }
                    });
                    return;
                }

                plugin.getVeriDepo().sonAlimKaydet(uuid, simdi);

                Bukkit.getScheduler().runTask(plugin, () -> {
                    bekleyenler.remove(uuid);
                    if (!oyuncu.isOnline()) {
                        return;
                    }
                    HashMap<Integer, ItemStack> artan = oyuncu.getInventory().addItem(new ItemStack(Material.DIAMOND, miktar));
                    if (!artan.isEmpty()) {
                        for (ItemStack esya : artan.values()) {
                            oyuncu.getWorld().dropItemNaturally(oyuncu.getLocation(), esya);
                        }
                        plugin.mesajGonder(oyuncu, "envanter-dolu");
                    }
                    plugin.mesajGonder(oyuncu, "hediye-alindi", "{miktar}", String.valueOf(miktar));
                });
            } catch (Exception e) {
                e.printStackTrace();
                Bukkit.getScheduler().runTask(plugin, () -> {
                    bekleyenler.remove(uuid);
                    if (oyuncu.isOnline()) {
                        plugin.mesajGonder(oyuncu, "hata");
                    }
                });
            }
        });

        return true;
    }

    private String sureYaz(long ms) {
        long sn = Math.max(1L, ms / 1000L);
        long saat = sn / 3600L;
        long dk = (sn % 3600L) / 60L;
        long kalanSn = sn % 60L;

        String yazi = "";
        if (saat > 0) {
            yazi += saat + " saat ";
        }
        if (dk > 0) {
            yazi += dk + " dakika ";
        }
        if (kalanSn > 0 || yazi.isEmpty()) {
            yazi += kalanSn + " saniye";
        }
        return yazi.trim();
    }
}
