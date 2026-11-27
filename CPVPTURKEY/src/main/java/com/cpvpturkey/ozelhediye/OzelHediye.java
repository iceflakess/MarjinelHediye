package com.cpvpturkey.ozelhediye;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public class OzelHediye extends JavaPlugin {

    private VeriDepo veriDepo;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        veriDepo = new VeriDepo(this);
        if (!veriDepo.baslat()) {
            getLogger().severe("Veri depolama baslatilamadi!");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        getCommand("özelhediye").setExecutor(new HediyeKomut(this));
    }

    @Override
    public void onDisable() {
        if (veriDepo != null) {
            veriDepo.kapat();
        }
    }

    public VeriDepo getVeriDepo() {
        return veriDepo;
    }

    public void mesajGonder(CommandSender gonderen, String anahtar) {
        mesajGonder(gonderen, anahtar, null, null);
    }

    public void mesajGonder(CommandSender gonderen, String anahtar, String yerTutucu, String deger) {
        String metin = getConfig().getString("mesajlar." + anahtar);
        if (metin == null || metin.isEmpty()) {
            return;
        }
        if (yerTutucu != null && deger != null) {
            metin = metin.replace(yerTutucu, deger);
        }
        Component mesaj = LegacyComponentSerializer.legacyAmpersand().deserialize(metin);
        gonderen.sendMessage(mesaj);
    }
}
