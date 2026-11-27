package com.cpvpturkey.ozelhediye;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

public class VeriDepo {

    private final OzelHediye plugin;
    private boolean mysqlModu;
    private HikariDataSource hikari;
    private File veriDosyasi;
    private YamlConfiguration veriYaml;

    public VeriDepo(OzelHediye plugin) {
        this.plugin = plugin;
    }

    public boolean baslat() {
        String tur = plugin.getConfig().getString("depolama", "dosya");
        mysqlModu = tur.equalsIgnoreCase("mysql");

        if (mysqlModu) {
            String host = plugin.getConfig().getString("mysql.host", "localhost");
            int port = plugin.getConfig().getInt("mysql.port", 3306);
            String db = plugin.getConfig().getString("mysql.veritabani", "minecraft");
            String kullanici = plugin.getConfig().getString("mysql.kullanici", "root");
            String sifre = plugin.getConfig().getString("mysql.sifre", "");

            try {
                HikariConfig cfg = new HikariConfig();
                cfg.setJdbcUrl("jdbc:mysql://" + host + ":" + port + "/" + db + "?useSSL=false&characterEncoding=utf8");
                cfg.setUsername(kullanici);
                cfg.setPassword(sifre);
                cfg.setMaximumPoolSize(5);

                hikari = new HikariDataSource(cfg);

                try (Connection con = hikari.getConnection();
                     Statement st = con.createStatement()) {
                    st.executeUpdate("CREATE TABLE IF NOT EXISTS ozel_hediye (uuid VARCHAR(36) PRIMARY KEY, son_alim BIGINT NOT NULL)");
                }
                return true;
            } catch (SQLException e) {
                e.printStackTrace();
                return false;
            }
        }

        veriDosyasi = new File(plugin.getDataFolder(), "veriler.yml");
        if (!veriDosyasi.exists()) {
            try {
                plugin.getDataFolder().mkdirs();
                veriDosyasi.createNewFile();
            } catch (IOException e) {
                e.printStackTrace();
                return false;
            }
        }
        veriYaml = YamlConfiguration.loadConfiguration(veriDosyasi);
        return true;
    }

    public long sonAlimGetir(UUID uuid) throws SQLException {
        if (mysqlModu) {
            try (Connection con = hikari.getConnection();
                 PreparedStatement ps = con.prepareStatement("SELECT son_alim FROM ozel_hediye WHERE uuid = ?")) {
                ps.setString(1, uuid.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getLong("son_alim");
                    }
                    return 0L;
                }
            }
        }

        synchronized (this) {
            return veriYaml.getLong(uuid.toString(), 0L);
        }
    }

    public void sonAlimKaydet(UUID uuid, long zaman) throws SQLException, IOException {
        if (mysqlModu) {
            try (Connection con = hikari.getConnection();
                 PreparedStatement ps = con.prepareStatement("INSERT INTO ozel_hediye (uuid, son_alim) VALUES (?, ?) ON DUPLICATE KEY UPDATE son_alim = ?")) {
                ps.setString(1, uuid.toString());
                ps.setLong(2, zaman);
                ps.setLong(3, zaman);
                ps.executeUpdate();
            }
            return;
        }

        synchronized (this) {
            veriYaml.set(uuid.toString(), zaman);
            veriYaml.save(veriDosyasi);
        }
    }

    public void kapat() {
        if (hikari != null && !hikari.isClosed()) {
            hikari.close();
        }
    }
}
