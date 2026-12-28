package pl.novamarket;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class MarketConfig {
    public boolean enabled = false;
    public boolean autoBuy = false;
    public boolean unitPrice = true;
    public int scanDelayMs = 180;
    public int confirmDelayMs = 250;
    public String lorePricePattern = "(?i).*(?:koszt|cena|price).*?([0-9][0-9 .,]*[kmbt]?).*";
    public List<Rule> rules = new ArrayList<>();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("novamarket.json");
    public void load() { try { if (Files.exists(FILE)) { MarketConfig c = GSON.fromJson(Files.readString(FILE), MarketConfig.class); if (c != null) { enabled=c.enabled; autoBuy=c.autoBuy; unitPrice=c.unitPrice; scanDelayMs=c.scanDelayMs; confirmDelayMs=c.confirmDelayMs; lorePricePattern=c.lorePricePattern; rules=c.rules == null ? new ArrayList<>() : c.rules; } } } catch (Exception ignored) {} }
    public void save() { try { Files.createDirectories(FILE.getParent()); Files.writeString(FILE, GSON.toJson(this)); } catch (Exception ignored) {} }
    public static final class Rule {
        public String itemName = "";
        public double maxPrice = 0;
        public boolean enabled = true;
        public Rule() {}
        public Rule(String name, double price) { itemName=name; maxPrice=price; }
    }
}
