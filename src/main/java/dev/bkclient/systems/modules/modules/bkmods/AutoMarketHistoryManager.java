package dev.bkclient.systems.modules.modules.bkmods;

import dev.bkclient.BKClientInit;
import dev.bkclient.systems.event.EventListener;
import dev.bkclient.systems.event.impl.network.ReceivePacketEvent;
import dev.bkclient.systems.localization.Localizator;
import dev.bkclient.systems.modules.modules.bkmods.automarket.MinestarMessages;
import dev.bkclient.systems.modules.modules.bkmods.automarket.MinestarPacketRouter;
import dev.bkclient.systems.notifications.NotificationType;
import dev.bkclient.utility.game.ScoreboardUtility;
import dev.bkclient.utility.interfaces.IMinecraft;
import dev.bkclient.utility.inventory.ItemStackExtractor;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BundleS2CPacket;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.text.Text;
import org.slf4j.LoggerFactory;

public class AutoMarketHistoryManager implements IMinecraft {
   private static final Pattern BK_RE_0 = Pattern.compile("0+$");
   private static final Pattern BK_RE_1 = Pattern.compile("\\.$");
   private static final Pattern BK_RE_2 = Pattern.compile("[^0-9.kmld]");
   private static final Pattern BK_RE_3 = Pattern.compile("[^0-9.]");
   private static final Pattern BK_RE_4 = Pattern.compile("\\s+");
   private static AutoMarketHistoryManager instance;
   private int boughtCount = 0;
   private int soldCount = 0;
   private int listedCount = 0;
   private String lastListingMessage = "";
   private long lastListingNanos;
   private double totalProfit = 0.0;
   private double walletBalance = -1.0;
   private long startTime;
   private final List<AutoMarketHistoryManager.HistoryEntry> history = new CopyOnWriteArrayList<>();
   private final MinestarPacketRouter minestarPackets = new MinestarPacketRouter();
   private final EventListener<ReceivePacketEvent> onReceivePacket = event -> {
      Packet<?> p = event.getPacket();
      if (!(p instanceof BundleS2CPacket bundle)) {
         if (p instanceof GameMessageS2CPacket || p instanceof TitleS2CPacket || p instanceof SubtitleS2CPacket) {
            AutoMarket market = BKClientInit.getInstance().getModuleManager().getModule(AutoMarket.class);
            if (market != null && market.minestarMode.isEnabled()) {
               ClientPlayNetworkHandler connection = mc.getNetworkHandler();
               mc.execute(() -> {
                  if (connection != null && connection == mc.getNetworkHandler() && market.minestarMode.isEnabled()) {
                     this.handleMinestarPacket(p, connection, market.sellTax.getCurrentValue(), message -> {
                        if (market.isEnabled()) {
                           market.onMinestarMessage(message);
                        }
                     });
                  }
               });
            } else {
               if (p instanceof GameMessageS2CPacket packet) {
                  this.processChatMessage(packet.comp_763().getString().toLowerCase(Locale.ROOT));
               } else {
                  this.rapyTitlePacket(p);
               }
            }
         }
      } else {
         for (Packet<?> sub : bundle.getPackets()) {
            this.rapyTitlePacket(sub);
         }
      }
   };
   private static final Pattern RAPY_PRICE = Pattern.compile("za\\s+([\\d.,]+\\s?[kKmM]?)");
   private String lastRapyTitle = "";
   private long lastRapyTitleNanos;

   public static String formatPrice(double value) {
      double absVal = Math.abs(value);
      String suffix = "";
      double displayVal = absVal;
      if (absVal >= 1.0E9) {
         displayVal = absVal / 1.0E9;
         suffix = "MLD";
      } else if (absVal >= 1000000.0) {
         displayVal = absVal / 1000000.0;
         suffix = "M";
      } else if (absVal >= 1000.0) {
         displayVal = absVal / 1000.0;
         suffix = "K";
      }

      String formatted = String.format(Locale.US, "%.2f", displayVal);
      if (formatted.contains(".")) {
         formatted = BK_RE_1.matcher(BK_RE_0.matcher(formatted).replaceAll("")).replaceAll("");
      }

      return (value < 0.0 ? "-" : "") + formatted + suffix;
   }

   public static double parsePrice(String raw) {
      if (raw != null && !raw.isEmpty()) {
         String clean = raw.trim().toLowerCase().replace(",", ".");
         clean = BK_RE_2.matcher(clean).replaceAll("");
         double multiplier = 1.0;
         if (clean.endsWith("mld")) {
            multiplier = 1.0E9;
            clean = clean.substring(0, clean.length() - 3);
         } else if (clean.endsWith("m")) {
            multiplier = 1000000.0;
            clean = clean.substring(0, clean.length() - 1);
         } else if (clean.endsWith("k")) {
            multiplier = 1000.0;
            clean = clean.substring(0, clean.length() - 1);
         }

         clean = BK_RE_3.matcher(clean).replaceAll("");

         try {
            return Double.parseDouble(clean) * multiplier;
         } catch (Exception var5) {
            return -1.0;
         }
      } else {
         return -1.0;
      }
   }

   public void addSnipeEntry(String name, double price, int count, ItemStack stack, String wallet) {
      this.history.add(0, new AutoMarketHistoryManager.HistoryEntry(name, price, count, stack.copy(), wallet));
      if (this.history.size() > 5) {
         this.history.remove(this.history.size() - 1);
      }
   }

   private void rapyTitlePacket(Packet<?> p) {
      Text text = p instanceof SubtitleS2CPacket subtitle ? subtitle.comp_2280() : (p instanceof TitleS2CPacket title ? title.comp_2281() : null);
      if (text != null) {
         AutoMarket market = BKClientInit.getInstance().getModuleManager().getModule(AutoMarket.class);
         if (market != null && market.rapyMode.isEnabled()) {
            String shown = ItemStackExtractor.toReadablePlain(text).toLowerCase(Locale.ROOT).trim();
            if (!shown.isEmpty()) {
               mc.execute(() -> this.processRapyTitle(shown));
            }
         }
      }
   }

   public static boolean ownsRapyTitles() {
      AutoMarket market = BKClientInit.getInstance().getModuleManager().getModule(AutoMarket.class);
      return market != null && market.rapyMode.isEnabled() && !market.minestarMode.isEnabled();
   }

   private void processRapyTitle(String shown) {
      String plain = shown.replace('ł', 'l').replace('ś', 's').replace('ż', 'z').replace('ą', 'a').replace('ę', 'e');
      boolean purchase = plain.contains("kupiles przedmiot");
      boolean sale = !purchase && plain.contains("przedmiot zostal kupiony") && plain.contains(" za ") && !plain.contains("juz");
      if (purchase || sale) {
         long now = System.nanoTime();
         if (!plain.equals(this.lastRapyTitle) || now - this.lastRapyTitleNanos >= 300000000L) {
            this.lastRapyTitle = plain;
            this.lastRapyTitleNanos = now;
            double price = 0.0;
            Matcher matcher = RAPY_PRICE.matcher(plain);
            if (matcher.find()) {
               price = parsePrice(matcher.group(1).replace(" ", ""));
            }

            if (purchase) {
               this.boughtCount++;
               if (price > 0.0) {
                  this.addProfit(-price);
               }
            } else {
               this.soldCount++;
               this.decrementListed();
               if (price > 0.0) {
                  this.addProfit(price);
               }

               BKClientInit.getInstance()
                  .getNotificationManager()
                  .addNotificationOther(
                     NotificationType.SUCCESS,
                     "Auto-Market",
                     Localizator.translate("modules.notifications.auto_market.sold", price > 0.0 ? formatPrice(price) : "?")
                  );
            }
         }
      }
   }

   public void handleMinestarPacket(Packet<?> packet, Object connection, double sellTaxPercent, Consumer<MinestarPacketRouter.Message> consumer) {
      this.minestarPackets.accept(packet, connection, message -> {
         MinestarMessages.Event event = message.event();
         if (event != null) {
            switch (event.kind()) {
               case PURCHASE:
                  this.boughtCount++;
                  this.totalProfit = this.totalProfit - event.amount();
                  break;
               case LISTING:
                  this.listedCount++;
                  break;
               case SALE:
                  this.soldCount++;
                  this.decrementListed();
                  this.totalProfit = this.totalProfit + event.proceeds(sellTaxPercent);
               case LIMIT:
            }
         }

         consumer.accept(message);
      });
   }

   private void processChatMessage(String msg) {
      if (!msg.contains("prawdopodobnie")
         && !msg.contains("usunięt")
         && !msg.contains("nie jest już dostępny")
         && !msg.contains("już sprzedany")
         && !msg.contains("juz sprzedany")) {
         if (!msg.contains("you sold")
            && !msg.contains("sprzedaliś")
            && !msg.contains("sprzedano")
            && !msg.contains("sprzedany")
            && (!msg.contains("twój przedmiot") || !msg.contains("został kupiony"))
            && (!msg.contains("twoj przedmiot") || !msg.contains("zostal kupiony"))) {
            if (msg.contains("you bought") || msg.contains("kupiliś") || msg.contains("zakupiono") || msg.contains("zakupiłeś") || msg.contains("zakupileś")) {
               this.boughtCount++;
               this.extractPriceAndAddProfit(msg, false);
            } else if (!msg.contains("you listed") && !msg.contains("wystawiliś") && !msg.contains("wystawiono")) {
               if (msg.contains("balance") || msg.contains("stan konta")) {
                  this.extractBalance(msg);
               }
            } else {
               if (msg.contains("widoczny dla wszystkich")) {
                  return;
               }

               long now = System.nanoTime();
               if (msg.equals(this.lastListingMessage) && now - this.lastListingNanos < 250000000L) {
                  LoggerFactory.getLogger("BKClient-Market")
                     .info("[BKMarketDebug] listed duplicate ignored thread={} msg={}", Thread.currentThread().getName(), msg);
                  return;
               }

               this.lastListingMessage = msg;
               this.lastListingNanos = now;
               this.listedCount++;
               LoggerFactory.getLogger("BKClient-Market")
                  .info("[BKMarketDebug] listed={} thread={} msg={}", new Object[]{this.listedCount, Thread.currentThread().getName(), msg});
            }
         } else {
            this.soldCount++;
            this.decrementListed();
            this.extractPriceAndAddProfit(msg, true);
         }
      }
   }

   public AutoMarketHistoryManager() {
      instance = this;
      this.startTime = System.currentTimeMillis();
      BKClientInit.getInstance().getEventManager().subscribe(this);
   }

   public List<AutoMarketHistoryManager.HistoryEntry> getHistory() {
      return this.history;
   }

   public static AutoMarketHistoryManager getInstance() {
      return instance;
   }

   private void extractPriceAndAddProfit(String msg, boolean positive) {
      try {
         Pattern pattern = Pattern.compile("([\\d\\s.,]+[kKmMldLD]?)\\$");
         Matcher matcher = pattern.matcher(msg);
         double price = 0.0;
         if (matcher.find()) {
            price = parsePrice(matcher.group(1));
         } else {
            Matcher za = Pattern.compile("za\\s+([\\d.,]+[kKmMldLD]?)").matcher(msg);
            if (za.find()) {
               price = parsePrice(za.group(1));
            }
         }

         if (price > 0.0) {
            if (positive) {
               this.totalProfit += price;
            } else {
               this.totalProfit -= price;
            }
         }
      } catch (Exception var8) {
      }
   }

   private void extractBalance(String msg) {
      try {
         String numeric = BK_RE_3.matcher(msg).replaceAll(" ");
         String[] parts = BK_RE_4.split(numeric.trim());
         if (parts.length > 0) {
            this.walletBalance = Double.parseDouble(parts[parts.length - 1]);
         }
      } catch (Exception var4) {
      }
   }

   public int getBoughtCount() {
      return this.boughtCount;
   }

   public int getSoldCount() {
      return this.soldCount;
   }

   public int getListedCount() {
      return this.listedCount;
   }

   public double getTotalProfit() {
      return this.totalProfit;
   }

   public double getWalletBalance() {
      double current = ScoreboardUtility.getBalance();
      if (current >= 0.0) {
         this.walletBalance = current;
      }

      return this.walletBalance;
   }

   public void setWalletBalance(double walletBalance) {
      this.walletBalance = walletBalance;
   }

   public void addProfit(double amount) {
      this.totalProfit += amount;
   }

   public void incrementBought() {
      this.boughtCount++;
   }

   public void incrementSold() {
      this.soldCount++;
   }

   public void incrementListed() {
      this.listedCount++;
   }

   public void decrementListed() {
      if (this.listedCount > 0) {
         this.listedCount--;
      }
   }

   public void resetStats() {
      this.boughtCount = 0;
      this.soldCount = 0;
      this.listedCount = 0;
      this.totalProfit = 0.0;
      this.history.clear();
      this.startTime = System.currentTimeMillis();
      BKClientInit.getInstance()
         .getNotificationManager()
         .addNotificationOther(NotificationType.SUCCESS, "Auto-Market", Localizator.translate("modules.notifications.auto_market.stats_reset"));
   }

   public long getStartTime() {
      return this.startTime;
   }

   public record HistoryEntry(String name, double price, int count, ItemStack stack, String wallet) {
   }
}
