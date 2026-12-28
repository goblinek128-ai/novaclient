package dev.bkclient.systems.modules.modules.bkmods.automarket;

import dev.bkclient.BKClientInit;
import dev.bkclient.mixin.accessors.ScreenHandlerAccessor;
import dev.bkclient.protection.client.MarketBlankScreen;
import dev.bkclient.systems.localization.Localizator;
import dev.bkclient.systems.modules.modules.bkmods.AutoMarket;
import dev.bkclient.systems.modules.modules.bkmods.AutoMarketHistoryManager;
import dev.bkclient.systems.modules.modules.player.AutoLeave;
import dev.bkclient.systems.notifications.NotificationType;
import dev.bkclient.systems.setting.GuiSaveBatch;
import dev.bkclient.systems.setting.settings.rynek.PriceEntry;
import dev.bkclient.utility.game.ScoreboardUtility;
import dev.bkclient.utility.game.ScreenshotHelper;
import dev.bkclient.utility.game.XSK;
import dev.bkclient.utility.inventory.ItemStackExtractor;
import dev.bkclient.utility.network.DiscordWebhook;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Item.TooltipContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

public final class AutoMarketController {
   private static final Pattern BK_RE_0 = Pattern.compile("\\p{M}");
   private static final Pattern BK_RE_1 = Pattern.compile("§[0-9a-fk-or]");
   private static final Pattern PAGE_PATTERN = Pattern.compile(XSK.PAGE_REGEX);
   private static final long MODE_FIRST_SCAN_WINDOW_MS = 220L;
   public volatile boolean debugMode = false;
   private long lastDebugMs = 0L;
   private final MinecraftClient mc = MinecraftClient.getInstance();
   private final ScheduledExecutorService SCHEDULER = Executors.newScheduledThreadPool(2, r -> {
      Thread t = new Thread(r, "automarket-scheduler");
      t.setDaemon(true);
      return t;
   });
   private ScheduledFuture<?> SCAN_FUTURE = null;
   private volatile boolean active = false;
   private volatile boolean buyingItem = false;
   private volatile boolean purchasePending = false;
   private volatile boolean isRestarting = false;
   private volatile boolean isInsideConfirmScreen = false;
   private volatile long refreshBlockedUntil = 0L;
   private volatile boolean isAnarchia = false;
   private volatile boolean aggressiveMode = false;
   private volatile long purchaseSucceededUntil = 0L;
   private final AtomicBoolean buyLock = new AtomicBoolean(false);
   private final AtomicLong purchaseGeneration = new AtomicLong();
   private long buyingStartTime = 0L;
   private String startBuyTitle = "";
   private volatile long lastActionMs;
   private volatile long lastClickMs;
   private String lastPageSignature = "";
   private boolean waitingForConfirmMsg = false;
   private int confirmClickCount = 0;
   private String lastMatchedItemName = "";
   private String lastMatchedPrice = "";
   private double lastMatchedPriceDouble = 0.0;
   private int lastMatchedSlotId = -1;
   private int lastMatchedAmount = 0;
   private String lastMatchedLore = "";
   private String lastMatchedEnchants = "";
   private String webhookUrl = "";
   private volatile boolean webhookScreenshot = false;
   private String customMarketTitle = "";
   private volatile boolean ignoreMarketTitle = false;
   private volatile boolean minestarMode = false;
   private volatile boolean rapyMode = false;
   private volatile int minestarNextSlot = 53;
   private volatile int minestarPrevSlot = 52;
   private boolean minestarOnNextPage = true;
   private long marketFirstSeenTime = 0L;
   private long marketContinuousOpenTime = 0L;
   private boolean marketDetectedLogged = false;
   private long lastSyncId = -1L;
   private int lastSyncIdWhenBought = -1;
   private int cachedMarketItemCount = 0;
   private int cachedConfirmSlotFound = -1;
   private long cachedSlotAnalysisSyncId = -2L;
   private long screenFirstSeenTime = 0L;
   private boolean sortingConfirmed = false;
   public long sortingPauseUntil = 0L;
   private long sortClickGuardUntil = 0L;
   private long nextSortCheckMs = 0L;
   private long lastSortClickMs = 0L;
   private String sortIconBeforeClick = "";
   private long sortWaitSinceMs = 0L;
   private boolean sortClickedSinceConfirm = false;
   private boolean waitingForMarketOpen = false;
   private int openAttemptsLeft = 0;
   private long lastOpenAttemptMs = 0L;
   private long stuckInConfirmStartTime = 0L;
   private long lastFrozenCheckMs = 0L;
   private String idleMarketSignature = "";
   private long idleMarketSinceMs = 0L;
   private long lastIdleMarketResetMs = 0L;
   private static final long IDLE_MARKET_RESET_MS = 10000L;
   private long restartStartTime = 0L;
   private int extraRestartDelay = 0;
   private volatile long initialScanPauseUntil = 0L;
   private volatile long modeFirstScanWindowUntil = 0L;
   private final Map<Integer, Long> purchasedCache = new ConcurrentHashMap<>();
   private int consecutivePurchaseFailures = 0;
   private final Map<String, Long> tooExpensiveCache = new ConcurrentHashMap<>();
   private final Map<Integer, Long> invalidSlots = new ConcurrentHashMap<>();
   private final Set<Integer> currentMatches = ConcurrentHashMap.newKeySet();
   private ItemStack lastMatchedItemStack = ItemStack.EMPTY;
   private String lastKnownItem = "None";
   private String lastKnownPrice = "---";
   private final List<AutoMarketController.SnipeEntry> snipeHistory = new ArrayList<>();
   private volatile boolean isThreadedBuyActive = false;
   private volatile boolean isThreadedInitialClickActive = false;
   private String confirmItemName = "";
   private volatile String marketCommand = "/rynek";
   private volatile int sortingSlot = 53;
   private volatile int nextPageSlot = 51;
   private volatile int refreshSlot = 0;
   private volatile int confirmSlot = 11;
   private final AutoMarket module;
   private final AutoSellController autoSellController;
   private final AutoMarketScanner scanner;
   private volatile List<PriceEntry> entries = new ArrayList<>();
   private volatile Map<String, List<PriceEntry>> entryMap = new HashMap<>();
   private static volatile AutoMarketController INSTANCE;
   private volatile boolean fastPackets = true;
   private int lastFastConfirmSyncId = -1;
   private long lastFastConfirmMs = 0L;
   private final long[] offerPacketNanos = new long[64];
   private volatile long confirmPacketNanos = 0L;
   private volatile int confirmPacketSyncId = -1;
   private volatile boolean confirmLatencyLogged = true;
   private static final Pattern SERVER_COOLDOWN = Pattern.compile("nast.pny raz mo.esz to wykona. za (\\d+)\\s*ms");
   private volatile long serverCooldownUntil = 0L;
   private volatile String lastOfferLatency = null;
   private volatile int refreshDelayMs = 25;
   private volatile int confirmDelayMs = 50;
   private volatile int restartDelayMs = 800;
   private volatile int confirmAttempts = 5;
   private volatile String sortingKeyword = "najnowsz";
   private volatile long priceVersion = 0L;
   private int marketWindowId = -1;
   private BooleanSupplier pauseGate = () -> false;

   public void setScannerDebug(boolean enabled) {
      if (this.scanner != null) {
         this.scanner.debugMatch = enabled;
      }
   }

   public void setLoreRegex(String regex) {
      if (this.scanner != null) {
         this.scanner.setLoreRegex(regex);
      }
   }

   public void setLoreSellerRegex(String regex) {
      if (this.scanner != null) {
         this.scanner.setLoreSellerRegex(regex);
      }
   }

   private void confirmSortingDetected() {
      if (!this.sortingConfirmed) {
         this.sortingConfirmed = true;
         if (this.sortClickedSinceConfirm) {
            BKClientInit.getInstance()
               .getNotificationManager()
               .addNotificationOther(NotificationType.SUCCESS, XSK.LABEL_AUTO_MARKET, "§aWykryto sortowanie: " + XSK.KW_NAJNOWSZE);
         }

         this.sortClickedSinceConfirm = false;
         if (this.mc.player != null && this.mc.player.currentScreenHandler != null) {
            this.startThreadedScanner(this.mc.player.currentScreenHandler);
         }

         if (this.debugMode) {
            this.sendActionBar("§aSortowanie OK");
         }
      }
   }

   public Set<Integer> getCurrentMatches() {
      return this.currentMatches;
   }

   public List<PriceEntry> getEntries() {
      return this.entries;
   }

   public Map<String, List<PriceEntry>> getEntryMap() {
      return this.entryMap;
   }

   public AutoMarketController(AutoMarket module, AutoSellController autoSellController) {
      this.module = module;
      this.autoSellController = autoSellController;
      this.scanner = new AutoMarketScanner();
      this.autoSellController.setController(this);
      INSTANCE = this;
   }

   public void setFastPackets(boolean v) {
      this.fastPackets = v;
   }

   public static void onSlotPacket(int syncId, int slotId) {
      AutoMarketController controller = INSTANCE;
      if (controller != null) {
         controller.handleSlotPacket(syncId, slotId);
      }
   }

   private void handleSlotPacket(int syncId, int slotId) {
      if (this.active && !this.isRestarting && this.mc.player != null && !this.minestarMode && !this.rapyMode) {
         ScreenHandler handler = this.mc.player.currentScreenHandler;
         if (handler != null && handler.syncId == syncId) {
            long nanos = System.nanoTime();

            try {
               if (this.buyingItem || this.purchasePending) {
                  if (syncId != this.lastSyncIdWhenBought && syncId != this.confirmPacketSyncId) {
                     this.confirmPacketSyncId = syncId;
                     this.confirmPacketNanos = nanos;
                     this.confirmLatencyLogged = false;
                  }

                  if (this.fastPackets && (this.aggressiveMode || this.isAnarchia)) {
                     this.fastConfirm(handler, syncId);
                  }

                  return;
               }

               if (slotId >= 0 && slotId < this.offerPacketNanos.length) {
                  this.offerPacketNanos[slotId] = nanos;
               } else if (slotId < 0) {
                  Arrays.fill(this.offerPacketNanos, nanos);
               }

               if (this.fastPackets) {
                  this.fastScan(handler, syncId, slotId);
               }
            } catch (Exception var7) {
               BKClientInit.LOGGER.error("AutoMarket fast packet path failed", var7);
            }
         }
      }
   }

   private void fastConfirm(ScreenHandler handler, int syncId) {
      long now = System.currentTimeMillis();
      if (now >= this.purchaseSucceededUntil && syncId != this.lastSyncIdWhenBought) {
         String title = this.mc.currentScreen != null ? this.mc.currentScreen.getTitle().getString().toLowerCase() : "";
         int slot = this.findConfirmSlotID(handler.slots, title);
         if (slot >= 0) {
            if (syncId != this.lastFastConfirmSyncId || now - this.lastFastConfirmMs >= 40L) {
               this.lastFastConfirmSyncId = syncId;
               this.lastFastConfirmMs = now;
               this.isInsideConfirmScreen = true;
               this.logConfirmLatency("pakiet");
               this.sendClickPacket(syncId, slot, 0);
            }
         }
      }
   }

   private void fastScan(ScreenHandler handler, int syncId, int slotId) {
      if (syncId == this.lastSyncId && this.SCAN_FUTURE != null && !this.isInsideConfirmScreen && !this.pauseGate.getAsBoolean()) {
         long now = System.currentTimeMillis();
         if ((this.sortingConfirmed || this.minestarMode || this.rapyMode) && (this.minestarMode || this.rapyMode || now >= this.sortingPauseUntil)) {
            if (now >= this.serverCooldownUntil) {
               List<Slot> slots = handler.slots;
               int limit = Math.min(slots.size(), 45);
               int from = slotId < 0 ? 0 : slotId;
               int to = slotId < 0 ? limit : Math.min(slotId + 1, limit);
               if (from < to && this.hasFreeInventorySlot()) {
                  for (int i = from; i < to; i++) {
                     if (this.isOfferSlot(i) && now >= this.invalidSlots.getOrDefault(i, 0L)) {
                        Slot slot = slots.get(i);
                        if (slot != null && slot.hasStack()) {
                           AutoMarketScanner.ScanResult result = this.scanner.evaluateSlot(slot, this.entryMap, false);
                           if (result.matched
                              && !this.isItemPurchasedRecent(slot.id)
                              && !this.isItemTooExpensive(slot.getStack().getName().getString(), result.foundPrice)) {
                              if (!this.buyLock.compareAndSet(false, true)) {
                                 return;
                              }

                              if (this.active && !this.isRestarting && !this.purchasePending && !this.buyingItem) {
                                 this.buyingItem = true;
                                 this.purchaseGeneration.incrementAndGet();
                                 this.buyingStartTime = now;
                                 this.lastMatchedSlotId = slot.id;
                                 this.markItemPurchasedRecent(slot.id);
                                 this.currentMatches.add(slot.id);
                                 this.executePurchase(slot, result.foundPrice, result.entry, syncId);
                                 this.logOfferLatency(slot.id, "pakiet");
                                 this.sendClickPacket(syncId, slot.id, 0);
                                 return;
                              }

                              this.buyLock.set(false);
                              return;
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private boolean usesRealClicks() {
      return this.minestarMode || this.rapyMode;
   }

   private void clickOffer(ScreenHandler handler, int syncId, int slotId) {
      if (!this.usesRealClicks()) {
         this.sendClickPacket(syncId, slotId, 0);
      } else if (!AutoLeave.isStashing() && this.active) {
         this.clickSlot(handler, slotId, 0);
         if (this.lastMatchedItemStack != null) {
            this.startInitialClickFallback(syncId, slotId, this.lastMatchedItemStack.getName().getString());
         }
      }
   }

   private void onServerCooldown(long waitMs) {
      long now = System.currentTimeMillis();
      long wait = Math.min(Math.max(waitMs, 0L), 3000L) + 15L;
      this.serverCooldownUntil = Math.max(this.serverCooldownUntil, now + wait);
      BKClientInit.LOGGER.info("[AutoMarket] cooldown serwera: {} ms", waitMs);
      if (this.debugMode) {
         this.sendActionBar("§eCooldown serwera: §f" + waitMs + " ms");
      }

      if (this.buyingItem && !this.isInsideConfirmScreen && this.lastMatchedSlotId >= 0) {
         long generation = this.purchaseGeneration.get();
         int slotId = this.lastMatchedSlotId;
         int marketSyncId = this.lastSyncIdWhenBought;
         String expectedName = this.lastMatchedItemStack != null ? this.lastMatchedItemStack.getName().getString() : null;
         this.buyingStartTime = now + wait;
         this.SCHEDULER.schedule(() -> this.mc.execute(() -> {
            if (generation == this.purchaseGeneration.get() && this.active && this.buyingItem && !this.isInsideConfirmScreen && this.mc.player != null) {
               ScreenHandler h = this.mc.player.currentScreenHandler;
               if (h != null && h.syncId == marketSyncId && slotId < h.slots.size()) {
                  Slot slot = h.getSlot(slotId);
                  if (slot != null && slot.hasStack() && expectedName != null && slot.getStack().getName().getString().equals(expectedName)) {
                     this.logOfferLatency(slotId, "po cooldownie");
                     if (this.usesRealClicks()) {
                        this.clickSlot(h, slotId, 0);
                     } else {
                        this.sendClickPacket(marketSyncId, slotId, 0);
                     }
                  } else {
                     this.buyingItem = false;
                     this.buyLock.set(false);
                  }
               }
            }
         }), wait, TimeUnit.MILLISECONDS);
      }
   }

   private boolean isOfferSlot(int slotId) {
      return !this.isAnarchia || this.minestarMode || this.rapyMode || slotId % 9 >= 2;
   }

   private boolean hasFreeInventorySlot() {
      PlayerInventory inv = this.mc.player.getInventory();

      for (int i = 0; i < 36; i++) {
         if (inv.getStack(i).isEmpty()) {
            return true;
         }
      }

      return false;
   }

   private void logOfferLatency(int slotId, String path) {
      if (slotId >= 0 && slotId < this.offerPacketNanos.length && this.offerPacketNanos[slotId] != 0L) {
         String ms = String.format(Locale.ROOT, "%.2f", (System.nanoTime() - this.offerPacketNanos[slotId]) / 1000000.0);
         BKClientInit.LOGGER.info("[AutoMarket/latency] oferta slot {}: {} ms od pakietu ({})", new Object[]{slotId, ms, path});
         this.lastOfferLatency = ms + " ms (" + path + ")";
         if (this.debugMode) {
            this.sendActionBar("§7Oferta: §f" + this.lastOfferLatency);
         }
      }
   }

   private void sendActionBar(String msg) {
      this.mc.execute(() -> {
         if (this.mc.player != null) {
            this.mc.player.sendMessage(Text.literal("§8[§aAutoMarket§8] " + msg), true);
         }
      });
   }

   private void logConfirmLatency(String path) {
      if (!this.confirmLatencyLogged && this.confirmPacketNanos != 0L) {
         this.confirmLatencyLogged = true;
         String ms = String.format(Locale.ROOT, "%.2f", (System.nanoTime() - this.confirmPacketNanos) / 1000000.0);
         BKClientInit.LOGGER.info("[AutoMarket/latency] potwierdzenie: {} ms od okna ({})", ms, path);
         if (this.debugMode) {
            this.sendActionBar(
               (this.lastOfferLatency != null ? "§7Oferta: §f" + this.lastOfferLatency + " §8| " : "") + "§7Potwierdzenie: §f" + ms + " ms (" + path + ")"
            );
         }
      }
   }

   public void notifyRegistryChanged() {
      if (this.module == null || this.module.isLoading() || !GuiSaveBatch.defer(this, this::notifyRegistryChanged)) {
         this.priceVersion++;
         if (this.module != null && !this.module.isLoading()) {
            try {
               if (BKClientInit.getInstance().getConfigManager() != null && BKClientInit.getInstance().getConfigManager().getAutoSaveConfig() != null) {
                  BKClientInit.getInstance().getConfigManager().getAutoSaveConfig().save();
               }
            } catch (Exception var2) {
               var2.printStackTrace();
            }

            if (this.module.configManager != null) {
               String name = this.module.getActiveProfile();
               if (name == null || name.isEmpty()) {
                  name = "default";
               }

               this.module.configManager.save(name);
            }
         }
      }
   }

   public long getPriceVersion() {
      return this.priceVersion;
   }

   public AutoMarketScanner getScanner() {
      return this.scanner;
   }

   public void setEntries(List<PriceEntry> entries) {
      this.entries = entries;
      Map<String, List<PriceEntry>> map = new HashMap<>();
      if (entries != null) {
         for (PriceEntry e : entries) {
            String mat = e.getMaterial().toLowerCase();
            if (mat.startsWith(XSK.MINECRAFT_PFX)) {
               mat = mat.substring(XSK.MINECRAFT_PFX.length());
            }

            map.computeIfAbsent(mat, k -> new ArrayList<>()).add(e);
         }
      }

      this.entryMap = map;
   }

   public void setAggressiveMode(boolean v) {
      this.aggressiveMode = v && !this.isSortingDisabledForMode();
   }

   public void setMarketCommand(String v) {
      this.marketCommand = v;
   }

   public void setSortingKeyword(String v) {
      if (!this.rapyMode) {
         this.sortingKeyword = v;
      }
   }

   public void setIsAnarchia(boolean v) {
      this.isAnarchia = v;
      if (v && !this.isSortingDisabledForMode()) {
         this.aggressiveMode = true;
         this.sortingKeyword = XSK.SORT_KW_NOWSZE;
      }
   }

   public void setSortingSlot(int v) {
      if (!this.rapyMode) {
         this.sortingSlot = v;
      }
   }

   public void setNextPageSlot(int v) {
      this.nextPageSlot = v;
   }

   public void setConfirmDelayMs(int v) {
      this.confirmDelayMs = v;
   }

   public void setConfirmAttempts(int v) {
      this.confirmAttempts = v;
   }

   public void setRefreshDelayMs(int v) {
      this.refreshDelayMs = v;
   }

   public void setRestartDelayMs(int v) {
      this.restartDelayMs = v;
   }

   public void setCustomMarketTitle(String v) {
      this.customMarketTitle = v;
   }

   public void setIgnoreMarketTitle(boolean v) {
      this.ignoreMarketTitle = (this.minestarMode || this.rapyMode) && v;
   }

   public void setMinestarMode(boolean v) {
      if (this.minestarMode != v) {
         this.minestarOnNextPage = true;
         this.lastPageSignature = "";
      }

      this.minestarMode = v;
      this.ignoreMarketTitle = this.minestarMode || this.rapyMode;
      if (v) {
         this.sortingConfirmed = true;
         this.sortingPauseUntil = 0L;
      }
   }

   public void setRapyMode(boolean v) {
      if (this.rapyMode != v) {
         this.lastPageSignature = "";
      }

      this.rapyMode = v;
      this.ignoreMarketTitle = this.minestarMode || this.rapyMode;
      if (v) {
         this.aggressiveMode = false;
         this.sortingConfirmed = true;
         this.sortingPauseUntil = 0L;
      }
   }

   private boolean isSortingDisabledForMode() {
      return this.minestarMode || this.rapyMode;
   }

   public void setMinestarSlots(int nextSlot, int prevSlot) {
      this.minestarNextSlot = nextSlot;
      this.minestarPrevSlot = prevSlot;
   }

   public void setConfirmSlot(int v) {
      this.confirmSlot = v;
   }

   public void setRefreshSlot(int v) {
      this.refreshSlot = v;
   }

   public void setWebhookUrl(String v) {
      this.webhookUrl = v;
   }

   public void setWebhookScreenshot(boolean v) {
      this.webhookScreenshot = v;
   }

   public void setConfirmItemName(String v) {
      this.confirmItemName = v;
   }

   public boolean isActive() {
      return this.active;
   }

   public boolean isMarketWindow(int syncId) {
      return syncId == this.marketWindowId;
   }

   public boolean isBuyingItem() {
      return this.buyingItem;
   }

   public boolean isInsideConfirmScreen() {
      return this.isInsideConfirmScreen;
   }

   public int getSessionBought() {
      return AutoMarketHistoryManager.getInstance().getBoughtCount();
   }

   public double getSessionProfit() {
      return AutoMarketHistoryManager.getInstance().getTotalProfit();
   }

   public long getSessionStartTime() {
      return AutoMarketHistoryManager.getInstance().getStartTime();
   }

   public String getLastKnownItem() {
      return this.lastKnownItem;
   }

   public String getLastKnownPrice() {
      return this.lastKnownPrice;
   }

   public List<AutoMarketController.SnipeEntry> getSnipeHistory() {
      return this.snipeHistory;
   }

   public String getCurrentStatus() {
      return this.active ? (this.buyingItem ? "§eBUYING" : "§aSCANNING") : "§7IDLE";
   }

   public void start() {
      this.reset();
      if (this.autoSellController != null) {
         this.autoSellController.reset();
      }

      if (this.isSortingDisabledForMode()) {
         this.sortingConfirmed = true;
         this.sortingPauseUntil = 0L;
         this.initialScanPauseUntil = 0L;
      }

      this.active = true;
      this.sendFeedback("§aSkaner uruchomiony! Tryb: " + (this.aggressiveMode ? XSK.MODE_AGGRESSIVE : XSK.MODE_NORMAL));
   }

   public void cancel() {
      if (this.active) {
         this.active = false;
      }

      this.stopThreadedScanner();
      this.reset();
      if (this.autoSellController != null) {
         this.autoSellController.reset();
      }
   }

   public void onScreenRender(Text title, ScreenHandler handler, List<Slot> slots) {
      if (this.active && this.mc.player != null && this.mc.currentScreen != null) {
         if (slots != null && handler != null) {
            long now = System.currentTimeMillis();
            String currentTitle = title.getString().toLowerCase();
            int syncId = handler.syncId;
            boolean titleIsMarket = currentTitle.contains(XSK.TITLE_RYNEK)
               || currentTitle.contains(XSK.TITLE_AUKCJ)
               || currentTitle.contains(XSK.TITLE_AUCTION)
               || currentTitle.contains(XSK.TITLE_ITEMY)
               || currentTitle.contains("aukcje")
               || currentTitle.contains("aukcja")
               || !this.customMarketTitle.isEmpty() && currentTitle.contains(this.customMarketTitle.toLowerCase());
            int marketItemCount;
            int confirmSlotFound;
            if (syncId == this.cachedSlotAnalysisSyncId) {
               marketItemCount = this.cachedMarketItemCount;
               confirmSlotFound = this.cachedConfirmSlotFound;
            } else {
               marketItemCount = 0;
               confirmSlotFound = -1;

               for (int i = 0; i < Math.min(slots.size(), 54); i++) {
                  boolean needSeller = marketItemCount < 5;
                  boolean needConfirm = confirmSlotFound == -1;
                  if (!needSeller && !needConfirm) {
                     break;
                  }

                  Slot s = slots.get(i);
                  if (s != null && s.hasStack()) {
                     long invalidUntil = this.invalidSlots.getOrDefault(i, 0L);
                     if (now >= invalidUntil) {
                        ItemStack stack = s.getStack();
                        String name = stack.getName().getString().toLowerCase();

                        List<Text> tooltip;
                        try {
                           tooltip = stack.getTooltip(TooltipContext.DEFAULT, null, TooltipType.BASIC);
                        } catch (Exception var25) {
                           continue;
                        }

                        boolean hasSellerLore = false;
                        boolean hasPriceLore = false;
                        if (needSeller || needConfirm) {
                           for (Text t : tooltip) {
                              String line = t.getString().toLowerCase();
                              if (line.contains("wystawi") || line.contains("seller")) {
                                 hasSellerLore = true;
                              }

                              if (line.contains("cena")
                                 || line.contains("koszt")
                                 || line.contains("$")
                                 || line.contains("waluta")
                                 || line.contains("monet")
                                 || line.contains("kredyt")
                                 || line.contains("price")) {
                                 hasPriceLore = true;
                              }

                              if (hasSellerLore && hasPriceLore) {
                                 break;
                              }
                           }
                        }

                        if (needSeller && hasSellerLore) {
                           marketItemCount++;
                        }

                        if (needConfirm && !hasSellerLore) {
                           boolean isConfirm = this.confirmItemName != null && !this.confirmItemName.isEmpty()
                              ? name.contains(this.confirmItemName.toLowerCase())
                              : name.contains(XSK.KW_POTWIERDZ1)
                                 || name.contains(XSK.KW_POTWIERDZ2)
                                 || name.contains(XSK.KW_CONFIRM)
                                 || name.contains(XSK.KW_ZAKUP)
                                 || name.contains(XSK.KW_POTWIERDZANIE)
                                 || name.contains(XSK.KW_NA_PEWNO)
                                 || name.contains(XSK.KW_SURE)
                                 || currentTitle.contains("zakup") && name.contains("produkt");
                           boolean isCancelOnly = !isConfirm && (name.contains(XSK.KW_ANULUJ) || name.contains(XSK.KW_CANCEL));
                           if (isConfirm) {
                              confirmSlotFound = i;
                           } else if (isCancelOnly && confirmSlotFound == -1) {
                              confirmSlotFound = -2;
                           }
                        }
                     }
                  }
               }

               this.cachedMarketItemCount = marketItemCount;
               this.cachedConfirmSlotFound = confirmSlotFound;
               this.cachedSlotAnalysisSyncId = syncId;
            }

            boolean confirmKeywords = confirmSlotFound >= 0
               || confirmSlotFound == -2
               || currentTitle.contains(XSK.KW_NA_PEWNO)
               || currentTitle.contains(XSK.KW_SURE)
               || currentTitle.contains(XSK.KW_POTWIERDZ1)
               || currentTitle.contains(XSK.KW_POTWIERDZ2)
               || currentTitle.contains(XSK.KW_CONFIRM)
               || currentTitle.contains("zakup") && marketItemCount <= 1;
            boolean looksLikeMarket = (this.minestarMode || this.rapyMode) && this.ignoreMarketTitle || titleIsMarket || marketItemCount >= 2;
            boolean needsPlayer = currentTitle.contains("captcha")
               || currentTitle.contains("weryfik")
               || currentTitle.contains("verif")
               || currentTitle.contains("kliknij")
               || currentTitle.contains("robot");
            this.marketWindowId = needsPlayer || !titleIsMarket && marketItemCount < 2 && (!confirmKeywords || !this.buyingItem && !this.purchasePending)
               ? -1
               : syncId;
            if (this.lastSyncId != syncId) {
               this.screenFirstSeenTime = now;
               this.lastSyncId = syncId;
               if (this.isAnarchia && !this.isSortingDisabledForMode()) {
                  this.sortingConfirmed = false;
                  this.nextSortCheckMs = 0L;
                  this.lastSortClickMs = 0L;
                  this.sortWaitSinceMs = now;
               }

               this.stuckInConfirmStartTime = 0L;
               this.isThreadedBuyActive = false;
               this.isThreadedInitialClickActive = false;
               String address = this.mc.getCurrentServerEntry() != null ? this.mc.getCurrentServerEntry().address.toLowerCase() : "";
               boolean isAn = address.contains(XSK.ANARCHIA_GG) || address.contains(XSK.ANARCHIA_PL);
               if (isAn && !this.isSortingDisabledForMode()) {
                  this.setSortingSlot(53);
                  this.setNextPageSlot(51);
                  this.setSortingKeyword(XSK.SORT_KW_NOWSZE);
                  this.setAggressiveMode(true);
                  this.isAnarchia = true;
               }

               if (this.active && looksLikeMarket && !confirmKeywords) {
                  if (this.isSortingDisabledForMode()) {
                     this.modeFirstScanWindowUntil = now + 220L;
                  }

                  this.startThreadedScanner(handler);
               } else {
                  this.stopThreadedScanner();
               }
            }

            if (!this.buyingItem && !this.purchasePending) {
               if (looksLikeMarket && !this.marketDetectedLogged) {
                  this.sendFeedback(Localizator.translate("modules.notifications.auto_market.market_detected"));
                  this.marketDetectedLogged = true;
               }

               if (this.active && !this.buyingItem) {
                  int emptySlots = 0;
                  PlayerInventory inv = this.mc.player.getInventory();

                  for (int i = 0; i < 36; i++) {
                     if (inv.getStack(i).isEmpty()) {
                        emptySlots++;
                     }
                  }

                  if (emptySlots < 1) {
                     String msg = Localizator.translate("modules.notifications.auto_market.inventory_full");
                     this.sendFeedback("§c" + msg);
                     BKClientInit.getInstance().getNotificationManager().addNotification(NotificationType.ERROR, msg);
                     this.active = false;
                     if (this.webhookUrl != null && !this.webhookUrl.isEmpty()) {
                        String serverAddr = this.mc.getCurrentServerEntry() != null ? this.mc.getCurrentServerEntry().address : "local";
                        DiscordWebhook.sendFullInventoryNotification(this.webhookUrl, serverAddr);
                     }

                     return;
                  }
               }

               boolean isMarket = marketItemCount > 1 || looksLikeMarket && !confirmKeywords;
               if (this.marketContinuousOpenTime > 0L && looksLikeMarket && !confirmKeywords) {
                  isMarket = true;
               }

               this.isInsideConfirmScreen = confirmKeywords && !isMarket;
               if (isMarket && !this.isRestarting && !this.purchasePending) {
                  if (this.minestarMode || this.rapyMode) {
                     this.sortingConfirmed = true;
                     this.sortingPauseUntil = 0L;
                  }

                  if (this.buyingItem && now - this.buyingStartTime > 1000L) {
                     this.buyingItem = false;
                     this.buyLock.set(false);
                     this.isInsideConfirmScreen = false;
                  }

                  if (this.marketFirstSeenTime == 0L) {
                     this.marketFirstSeenTime = now;
                  }

                  if (this.marketContinuousOpenTime == 0L) {
                     this.marketContinuousOpenTime = now;
                  }

                  String currentMarketSignature = this.buildPageSignature(slots);
                  if (!currentMarketSignature.equals(this.idleMarketSignature)) {
                     this.idleMarketSignature = currentMarketSignature;
                     this.idleMarketSinceMs = now;
                  } else if (!this.buyingItem
                     && !this.purchasePending
                     && this.idleMarketSinceMs > 0L
                     && now - this.idleMarketSinceMs >= 10000L
                     && now - this.lastIdleMarketResetMs >= 10000L) {
                     this.lastIdleMarketResetMs = now;
                     this.sendFeedback("§c[Watchdog] /ah bez zmian przez 10 s — hard reset rynku");
                     this.restartScan(now, 500, true);
                     return;
                  }

                  if (this.aggressiveMode && !this.isSortingDisabledForMode()) {
                     if (this.handleSortingOnly(handler, slots, syncId, now, this.sortingKeyword)) {
                        if (!this.buyingItem && !this.purchasePending) {
                           this.currentMatches.clear();
                        }

                        return;
                     }
                  } else {
                     if (!this.isSortingDisabledForMode() && now < this.initialScanPauseUntil) {
                        this.currentMatches.clear();
                        return;
                     }

                     this.handlePageNavigation(handler, slots, title, now);
                  }

                  if (this.autoSellController != null
                     && !this.autoSellController.isPauseActive()
                     && this.entries != null
                     && this.autoSellController.shouldTriggerPause(this.marketContinuousOpenTime, this.lastActionMs)
                     && this.autoSellController.hasItemsToSell(this.entries)) {
                     this.autoSellController.startPause();
                     this.sendFeedback("§e[Auto-Sell] Zamykanie rynku...");
                     this.closeScreen();
                     return;
                  }
               } else {
                  this.marketFirstSeenTime = 0L;
                  this.stopThreadedScanner();
               }

               if (this.active && !this.isRestarting) {
                  if (confirmKeywords && (this.buyingItem || this.purchasePending)) {
                     String cleanTitle = currentTitle.toLowerCase();
                     boolean isSuccess = cleanTitle.contains(XSK.KW_ZAKUPION) || cleanTitle.contains(XSK.KW_SUKCES);
                     boolean isFail = cleanTitle.contains(XSK.KW_ERROR) || cleanTitle.contains(XSK.KW_BLAD_PL);
                     this.handleConfirmScreen(handler, syncId, currentTitle, now, confirmKeywords, isSuccess, isFail);
                  }
               }
            } else {
               String cleanTitle = currentTitle.toLowerCase();
               boolean isSuccess = cleanTitle.contains(XSK.KW_ZAKUPION)
                  || cleanTitle.contains(XSK.KW_SUKCES)
                  || cleanTitle.contains(XSK.KW_POMYSLN)
                  || cleanTitle.contains(XSK.KW_BOUGHT)
                  || cleanTitle.contains(XSK.KW_GRATULACJ);
               boolean isFail = cleanTitle.contains(XSK.KW_BRAK3)
                  || cleanTitle.contains(XSK.KW_BRAK2)
                  || cleanTitle.contains(XSK.KW_JUZ_SPRZEDAN)
                  || cleanTitle.contains(XSK.KW_USUNIETO)
                  || cleanTitle.contains(XSK.KW_PRAWDOPODOBNIE)
                  || cleanTitle.contains(XSK.KW_ERROR)
                  || cleanTitle.contains(XSK.KW_BLAD_PL);
               this.handleConfirmScreen(handler, syncId, currentTitle, now, confirmKeywords, isSuccess, isFail);
            }
         }
      }
   }

   private void handleConfirmScreen(
      ScreenHandler handler, int syncId, String currentTitle, long now, boolean confirmKeywords, boolean isSuccess, boolean isFail
   ) {
      if (now >= this.purchaseSucceededUntil) {
         if (confirmKeywords) {
            this.isInsideConfirmScreen = true;
         }

         if (!this.buyingItem && !this.purchasePending) {
            if (this.stuckInConfirmStartTime == 0L) {
               this.stuckInConfirmStartTime = now;
            } else if (now - this.stuckInConfirmStartTime > 2000L) {
               this.stuckInConfirmStartTime = 0L;
               this.isInsideConfirmScreen = false;
               this.sendFeedback("§cZacięcie na ekranie potwierdzenia — restart!");
               this.restartScan(now, 500);
            }
         } else {
            this.stuckInConfirmStartTime = 0L;
            if (this.buyingItem && now - this.buyingStartTime > 6000L) {
               this.buyingItem = false;
               this.buyLock.set(false);
               this.isInsideConfirmScreen = false;
               this.isThreadedBuyActive = false;
               this.sendFeedback("§cTimeout zakupu — restart!");
               this.restartScan(now, 1000);
            } else {
               int confirmDelay = this.confirmDelayMs > 0 ? this.confirmDelayMs : 10;
               int targetSlot = this.findConfirmSlotID(handler.slots, currentTitle);
               if (targetSlot == -1) {
                  targetSlot = this.confirmSlot;
               }

               boolean windowDelayPassed = now - this.screenFirstSeenTime >= confirmDelay;
               boolean confirmSlotDetected = this.findConfirmSlotID(handler.slots, currentTitle) != -1;
               boolean confirmVisible = confirmKeywords || confirmSlotDetected;
               if (confirmVisible && windowDelayPassed) {
                  if ((this.aggressiveMode || this.isAnarchia) && !this.usesRealClicks()) {
                     if (!this.isThreadedBuyActive) {
                        this.startThreadedBuy(syncId, targetSlot, confirmDelay);
                     }
                  } else if (now - this.lastActionMs > confirmDelay) {
                     if (this.confirmClickCount < this.confirmAttempts) {
                        this.logConfirmLatency("render");
                        this.clickSlot(handler, targetSlot, 0);
                        this.confirmClickCount++;
                        this.lastActionMs = now;
                        this.sendFeedback("§ePotwierdzanie: slot " + targetSlot + " (próba " + this.confirmClickCount + "/" + this.confirmAttempts + ")");
                     } else {
                        this.buyingItem = false;
                        this.buyLock.set(false);
                        this.sendFeedback("§cMax attempts reached.");
                        this.restartScan(now, 1000);
                     }
                  }
               }
            }
         }
      }
   }

   private boolean handleSortingOnly(ScreenHandler handler, List<Slot> slots, int syncId, long now, String keyword) {
      if (this.isSortingDisabledForMode()) {
         this.sortingConfirmed = true;
         this.sortingPauseUntil = 0L;
         return false;
      } else if (!this.buyingItem && !this.purchasePending) {
         if (this.isAnarchia && !this.sortingConfirmed && this.sortWaitSinceMs == 0L) {
            this.sortWaitSinceMs = now;
         }

         boolean sortWaitOver = this.sortWaitSinceMs > 0L && now - this.sortWaitSinceMs > 3000L;
         if (this.sortingSlot >= 0 && this.sortingSlot < handler.slots.size()) {
            Slot sortSlot = handler.getSlot(this.sortingSlot);
            if (sortSlot != null && sortSlot.hasStack()) {
               if (this.isAnarchia) {
                  if (this.sortingConfirmed && now < this.nextSortCheckMs) {
                     return false;
                  } else {
                     String iconSig = sortIconSignature(sortSlot.getStack());
                     if (!this.sortingConfirmed && this.lastSortClickMs > 0L) {
                        long since = now - this.lastSortClickMs;
                        if (since < 150L || iconSig.equals(this.sortIconBeforeClick) && since < 700L) {
                           return true;
                        }
                     }

                     int state = anarchiaSortState(sortSlot.getStack());
                     if (state == -1 && !this.sortingConfirmed && !sortWaitOver) {
                        return true;
                     } else if (state != 0) {
                        this.sortWaitSinceMs = 0L;
                        this.nextSortCheckMs = now + 2000L;
                        this.lastSortClickMs = 0L;
                        this.confirmSortingDetected();
                        return false;
                     } else {
                        this.sortingConfirmed = false;
                        this.sortIconBeforeClick = iconSig;
                        this.sortClickedSinceConfirm = true;
                        this.mc
                           .execute(
                              () -> {
                                 if (this.active
                                    && this.mc.player != null
                                    && this.mc.player.currentScreenHandler != null
                                    && this.mc.player.currentScreenHandler.syncId == syncId) {
                                    this.sendClickPacket(syncId, this.sortingSlot, 1);
                                 }
                              }
                           );
                        this.lastSortClickMs = now;
                        this.lastClickMs = now;
                        this.lastActionMs = now;
                        return true;
                     }
                  }
               } else if (this.sortingConfirmed && now < this.sortingPauseUntil) {
                  return false;
               } else {
                  boolean isSorted = this.isNajnowszeSelected(sortSlot.getStack(), keyword);
                  if (now < this.sortingPauseUntil && this.sortingConfirmed) {
                     isSorted = true;
                  }

                  if (!isSorted) {
                     this.sortingConfirmed = false;
                     if (now - this.lastClickMs > 50L && now >= this.sortClickGuardUntil) {
                        this.mc
                           .execute(
                              () -> {
                                 if (this.active
                                    && this.mc.player != null
                                    && this.mc.player.currentScreenHandler != null
                                    && this.mc.player.currentScreenHandler.syncId == syncId) {
                                    int button = this.isAnarchia ? 1 : 0;
                                    this.sendClickPacket(syncId, this.sortingSlot, button);
                                 }
                              }
                           );
                        this.lastClickMs = now;
                        this.lastActionMs = now;
                        this.sortClickGuardUntil = now + (this.aggressiveMode ? Math.max(550, Math.min(900, this.refreshDelayMs + 200)) : 1500);
                     }

                     return true;
                  } else {
                     if (!this.sortingConfirmed) {
                        this.sortingConfirmed = true;
                        BKClientInit.getInstance()
                           .getNotificationManager()
                           .addNotificationOther(NotificationType.SUCCESS, XSK.LABEL_AUTO_MARKET, "§aWykryto sortowanie: " + XSK.KW_NAJNOWSZE);
                        if (this.mc.player != null && this.mc.player.currentScreenHandler != null) {
                           this.startThreadedScanner(this.mc.player.currentScreenHandler);
                        }
                     }

                     return false;
                  }
               }
            } else if (this.isAnarchia && !this.sortingConfirmed && !sortWaitOver) {
               return true;
            } else {
               this.sortingConfirmed = true;
               return false;
            }
         } else if (this.isAnarchia && !this.sortingConfirmed && !sortWaitOver) {
            return true;
         } else {
            this.sortingConfirmed = true;
            return false;
         }
      } else {
         return !this.isInsideConfirmScreen;
      }
   }

   private void handlePageNavigation(ScreenHandler handler, List<Slot> slots, Text title, long now) {
      if (!this.isSortingDisabledForMode() || now >= this.modeFirstScanWindowUntil) {
         if (this.minestarMode) {
            this.handleMinestarNavigation(handler, slots, now);
         } else if (this.rapyMode) {
            this.handleRapyRefresh(handler, now);
         } else {
            Slot nextSlot = this.findSlot(slots, this.nextPageSlot);
            String nextSlotName = nextSlot != null ? nextSlot.getStack().getName().getString() : "";
            int[] pages = this.extractPageNumbers(nextSlotName);
            if (pages == null) {
               pages = this.extractPageNumbers(title.getString());
            }

            if (pages != null && pages[0] >= pages[1] && pages[1] > 0) {
               this.restartScan(now);
            } else {
               String currentSignature = this.buildPageSignature(slots);
               if (nextSlot == null || nextSlot.getStack().isEmpty()) {
                  if (now - this.marketFirstSeenTime > 1500L) {
                     this.restartScan(now);
                  }
               } else if (currentSignature.equals(this.lastPageSignature)) {
                  if (now - this.lastClickMs > 800L) {
                     this.restartScan(now);
                  }
               } else {
                  this.purchasedCache.clear();
                  this.invalidSlots.clear();
                  this.clickSlot(handler, this.nextPageSlot, 0);
                  this.lastClickMs = now;
                  this.lastActionMs = now;
                  this.lastPageSignature = currentSignature;
               }
            }
         }
      }
   }

   private void handleMinestarNavigation(ScreenHandler handler, List<Slot> slots, long now) {
      if (this.currentMatches.isEmpty()) {
         if (now - this.lastClickMs >= this.refreshDelayMs) {
            String currentSignature = this.buildPageSignature(slots);
            if (!currentSignature.equals(this.lastPageSignature)) {
               this.purchasedCache.clear();
               this.invalidSlots.clear();
               this.lastPageSignature = currentSignature;
            }

            int clickTarget = this.minestarOnNextPage ? this.minestarNextSlot : this.minestarPrevSlot;
            Slot targetSlot = this.findSlot(slots, clickTarget);
            if (targetSlot != null && !targetSlot.getStack().isEmpty()) {
               this.clickSlot(handler, clickTarget, 0);
               this.lastClickMs = now;
               this.lastActionMs = now;
               this.minestarOnNextPage = !this.minestarOnNextPage;
            } else {
               this.minestarOnNextPage = !this.minestarOnNextPage;
            }
         }
      }
   }

   private void handleRapyRefresh(ScreenHandler handler, long now) {
      if (now >= this.refreshBlockedUntil) {
         if (this.currentMatches.isEmpty()) {
            if (now - this.lastClickMs >= this.refreshDelayMs) {
               if (this.refreshSlot >= 0 && this.refreshSlot < handler.slots.size()) {
                  this.clickSlot(handler, this.refreshSlot, 1);
                  this.lastClickMs = now;
                  this.lastActionMs = now;
               }
            }
         }
      }
   }

   public void executePurchase(Slot slot, double price, PriceEntry priceEntry, int syncId) {
      if (!this.mc.isOnThread()) {
         this.mc.execute(() -> this.executePurchase(slot, price, priceEntry, syncId));
      } else if (this.mc.player != null && this.mc.player.currentScreenHandler != null) {
         if (slot.id <= 53) {
            ItemStack stack = slot.getStack();
            this.lastMatchedItemName = this.resolveMatchedItemName(stack, priceEntry);
            this.lastMatchedAmount = stack.getCount();
            this.lastMatchedPriceDouble = price;
            this.lastMatchedPrice = formatPrice(price);
            this.captureMatchedDetails(stack);
            long now = System.currentTimeMillis();
            this.lastActionMs = now;
            this.confirmClickCount = 0;
            this.startBuyTitle = this.mc.currentScreen != null ? this.mc.currentScreen.getTitle().getString().toLowerCase() : "";
            this.lastMatchedSlotId = slot.id;
            this.lastMatchedItemStack = stack.copy();
            this.purchasePending = false;
            this.lastSyncIdWhenBought = this.mc.player.currentScreenHandler.syncId;
            this.currentMatches.clear();
            this.sendFeedback("§eMATCH FOUND: §f" + this.lastMatchedItemName + " §7(§a" + this.lastMatchedPrice + "§7)");
         }
      }
   }

   private String resolveMatchedItemName(ItemStack stack, PriceEntry priceEntry) {
      String entryName = this.readableEntryName(priceEntry);
      if (!entryName.isEmpty()) {
         return entryName;
      } else {
         String stackName = this.readableItemName(stack);
         return !stackName.isEmpty() ? stackName : "???";
      }
   }

   private String readableItemName(ItemStack stack) {
      return stack != null && !stack.isEmpty() ? ItemStackExtractor.toReadablePlain(stack.getName()) : "";
   }

   private String readableEntryName(PriceEntry priceEntry) {
      return priceEntry != null && priceEntry.getName() != null ? ItemStackExtractor.toReadablePlain(priceEntry.getName()) : "";
   }

   private String replacePolishLetters(String text) {
      return text == null
         ? ""
         : text.replace('ł', 'l')
            .replace('Ł', 'L')
            .replace('ą', 'a')
            .replace('Ą', 'A')
            .replace('ć', 'c')
            .replace('Ć', 'C')
            .replace('ę', 'e')
            .replace('Ę', 'E')
            .replace('ń', 'n')
            .replace('Ń', 'N')
            .replace('ó', 'o')
            .replace('Ó', 'O')
            .replace('ś', 's')
            .replace('Ś', 'S')
            .replace('ź', 'z')
            .replace('Ź', 'Z')
            .replace('ż', 'z')
            .replace('Ż', 'Z');
   }

   public void onTitleMessage(String cleanTextLower) {
      if (!this.minestarMode) {
         if (cleanTextLower != null && !cleanTextLower.isEmpty()) {
            if (this.active && (this.buyingItem || this.waitingForConfirmMsg || this.purchasePending)) {
               String normalizedTitle = BK_RE_0.matcher(Normalizer.normalize(cleanTextLower, Form.NFD)).replaceAll("");
               normalizedTitle = this.replacePolishLetters(normalizedTitle);
               boolean looksLikePurchaseResult = cleanTextLower.contains(XSK.KW_KUPILES1)
                  || cleanTextLower.contains(XSK.KW_KUPILES2)
                  || cleanTextLower.contains(XSK.KW_POMYSLNIE1)
                  || cleanTextLower.contains(XSK.KW_POMYSLNIE2)
                  || cleanTextLower.contains(XSK.KW_ZAKUPIONO1)
                  || cleanTextLower.contains(XSK.KW_ZAKUPIONO2)
                  || cleanTextLower.contains(XSK.KW_BOUGHT)
                  || cleanTextLower.contains(XSK.KW_SUKCES)
                  || cleanTextLower.contains("kupiłeś przedmiot")
                  || cleanTextLower.contains("kupiles przedmiot")
                  || normalizedTitle.contains("kupiles przedmiot za");
               boolean looksLikePurchaseFailure = cleanTextLower.contains(XSK.KW_PRAWDOPODOBNIE)
                  || cleanTextLower.contains(XSK.KW_NIEDOSTEPNY1)
                  || cleanTextLower.contains(XSK.KW_NIEDOSTEPNY2)
                  || cleanTextLower.contains(XSK.KW_SPRZEDANY1)
                  || cleanTextLower.contains(XSK.KW_SPRZEDANY2)
                  || cleanTextLower.contains(XSK.KW_SPRZEDANY3)
                  || cleanTextLower.contains(XSK.KW_KUPIONY1)
                  || cleanTextLower.contains(XSK.KW_KUPIONY2)
                  || cleanTextLower.contains(XSK.KW_ALREADY_SOLD)
                  || cleanTextLower.contains(XSK.KW_ALREADY_BOUGHT)
                  || cleanTextLower.contains(XSK.KW_USUNIETO)
                  || cleanTextLower.contains(XSK.KW_EXPIRED);
               boolean looksLikeNoMoney = cleanTextLower.contains(XSK.KW_BRAK1)
                  || cleanTextLower.contains(XSK.KW_BRAK2)
                  || cleanTextLower.contains(XSK.KW_BRAK3)
                  || cleanTextLower.contains(XSK.KW_BRAK4)
                  || cleanTextLower.contains(XSK.KW_BRAK5)
                  || cleanTextLower.contains(XSK.KW_NO_MONEY)
                  || cleanTextLower.contains(XSK.KW_INSUF);
               if (looksLikePurchaseResult || looksLikePurchaseFailure || looksLikeNoMoney) {
                  this.onChatMessage(Text.literal("§a" + cleanTextLower), true);
               }
            }
         }
      }
   }

   public void onChatMessage(Text message, boolean overlay) {
      if (!this.minestarMode) {
         this.processChatMessage(message, overlay, null, false);
      }
   }

   public void onMinestarChatMessage(Text message, MinestarMessages.Event event) {
      if (this.minestarMode) {
         if (event == null || event.kind() == MinestarMessages.Kind.PURCHASE) {
            this.processChatMessage(message, false, event, true);
         }
      }
   }

   private void processChatMessage(Text message, boolean overlay, MinestarMessages.Event minestarEvent, boolean minestarDispatch) {
      String rawText = ItemStackExtractor.toLegacy(message);
      String cleanText = BK_RE_1.matcher(rawText).replaceAll("").trim();
      String cleanTextLower = cleanText.toLowerCase();
      long now = System.currentTimeMillis();
      if (!rawText.contains("[" + XSK.CHAT_PREFIX + "]") && !rawText.contains(XSK.CHAT_PREFIX)) {
         if (!minestarDispatch && this.autoSellController != null) {
            this.autoSellController.onChatMessage(cleanTextLower);
         }

         if (this.active) {
            boolean hasFormatting = rawText.contains("§")
               || !message.getStyle().isEmpty()
               || message.getSiblings().stream().anyMatch(s -> !s.getStyle().isEmpty());
            boolean looksLikePlayerChat = cleanText.contains(" » ");
            if ((hasFormatting || minestarDispatch) && !looksLikePlayerChat) {
               Matcher cooldown = SERVER_COOLDOWN.matcher(cleanTextLower);
               if (cooldown.find()) {
                  this.onServerCooldown(Long.parseLong(cooldown.group(1)));
               } else {
                  boolean hasSuccess = minestarDispatch
                     ? minestarEvent != null
                     : cleanTextLower.contains(XSK.KW_KUPILES1)
                        || cleanTextLower.contains(XSK.KW_KUPILES2)
                        || cleanTextLower.contains(XSK.KW_POMYSLNIE1)
                        || cleanTextLower.contains(XSK.KW_POMYSLNIE2)
                        || cleanTextLower.contains(XSK.KW_ZAKUPIONO1)
                        || cleanTextLower.contains(XSK.KW_SUKCES)
                        || cleanTextLower.contains(XSK.KW_ZAKUPIONO2)
                        || cleanTextLower.contains(XSK.KW_BOUGHT)
                        || cleanTextLower.contains(XSK.KW_GRATULACJ);
                  boolean hasError = cleanTextLower.contains(XSK.KW_PRAWDOPODOBNIE)
                     || cleanTextLower.contains(XSK.KW_NIEDOSTEPNY1)
                     || cleanTextLower.contains(XSK.KW_NIEDOSTEPNY2)
                     || cleanTextLower.contains(XSK.KW_SPRZEDANY1)
                     || cleanTextLower.contains(XSK.KW_SPRZEDANY2)
                     || cleanTextLower.contains(XSK.KW_SPRZEDANY3)
                     || cleanTextLower.contains(XSK.KW_KUPIONY1)
                     || cleanTextLower.contains(XSK.KW_KUPIONY2)
                     || cleanTextLower.contains(XSK.KW_ALREADY_SOLD)
                     || cleanTextLower.contains(XSK.KW_ALREADY_BOUGHT)
                     || cleanTextLower.contains(XSK.KW_PRODUKT1)
                     || cleanTextLower.contains(XSK.KW_PRODUKT2)
                     || cleanTextLower.contains(XSK.KW_PRZEDMIOT1)
                     || cleanTextLower.contains(XSK.KW_PRZEDMIOT2)
                     || cleanTextLower.contains(XSK.KW_USUNIETO)
                     || cleanTextLower.contains(XSK.KW_WYGASL1)
                     || cleanTextLower.contains(XSK.KW_WYGASL2)
                     || cleanTextLower.contains(XSK.KW_EXPIRED);
                  boolean hasNoMoney = cleanTextLower.contains(XSK.KW_BRAK1)
                     || cleanTextLower.contains(XSK.KW_BRAK2)
                     || cleanTextLower.contains(XSK.KW_BRAK3)
                     || cleanTextLower.contains(XSK.KW_BRAK4)
                     || cleanTextLower.contains(XSK.KW_BRAK5)
                     || cleanTextLower.contains(XSK.KW_NO_MONEY)
                     || cleanTextLower.contains(XSK.KW_INSUF);
                  if (minestarDispatch && hasSuccess) {
                     hasError = false;
                     hasNoMoney = false;
                  }

                  if (!hasError || hasNoMoney || !this.buyingItem && !this.waitingForConfirmMsg && !this.purchasePending) {
                     if (!hasNoMoney || !this.buyingItem && !this.waitingForConfirmMsg && !this.purchasePending) {
                        if (hasSuccess && (this.buyingItem || this.waitingForConfirmMsg || this.purchasePending)) {
                           if (minestarDispatch) {
                              this.lastMatchedPriceDouble = minestarEvent.amount();
                              this.lastMatchedPrice = minestarEvent.displayPrice();
                           }

                           if (overlay && !AutoMarketHistoryManager.ownsRapyTitles()) {
                              AutoMarketHistoryManager historyManager = AutoMarketHistoryManager.getInstance();
                              if (historyManager != null) {
                                 historyManager.incrementBought();
                                 if (this.lastMatchedPriceDouble > 0.0) {
                                    historyManager.addProfit(-this.lastMatchedPriceDouble);
                                 }
                              }
                           }

                           this.sortingPauseUntil = now + 2000L;
                           this.marketContinuousOpenTime = 0L;
                           this.consecutivePurchaseFailures = 0;
                           if (this.lastMatchedSlotId != -1) {
                              this.markItemPurchasedRecent(this.lastMatchedSlotId);
                           }

                           this.buyingItem = false;
                           this.purchasePending = false;
                           this.buyLock.set(false);
                           this.waitingForConfirmMsg = false;
                           this.isInsideConfirmScreen = false;
                           this.purchaseSucceededUntil = now + 1000L;
                           this.lastActionMs = now - this.refreshDelayMs;
                           this.refreshBlockedUntil = now + 10L;
                           this.currentMatches.clear();
                           String boughtMsg = this.Local_translate_bought(this.lastMatchedItemName, this.lastMatchedPrice);
                           this.sendFeedback("§a" + boughtMsg);
                           BKClientInit.getInstance().getNotificationManager().addNotificationOther(NotificationType.SUCCESS, XSK.LABEL_AUTO_MARKET, boughtMsg);
                           if (this.webhookUrl != null && !this.webhookUrl.isEmpty()) {
                              String serverAddr = this.mc.getCurrentServerEntry() != null ? this.mc.getCurrentServerEntry().address : "local";
                              String _webhookUrl = this.webhookUrl;
                              String _itemName = this.lastMatchedItemName;
                              String _price = this.lastMatchedPrice;
                              int _amount = this.lastMatchedAmount;
                              String _enchants = this.lastMatchedEnchants;
                              String _lore = this.lastMatchedLore;
                              boolean _screenshot = this.webhookScreenshot;
                              if (_screenshot) {
                                 this.SCHEDULER.schedule(() -> this.mc.execute(() -> MarketBlankScreen.reveal(700L)), 1100L, TimeUnit.MILLISECONDS);
                              }

                              this.SCHEDULER
                                 .schedule(
                                    () -> this.mc
                                       .execute(
                                          () -> {
                                             byte[] shot = _screenshot ? ScreenshotHelper.takeScreenshotBytes() : null;
                                             DiscordWebhook.sendPurchaseNotificationWithScreenshot(
                                                _webhookUrl, _itemName, _price, serverAddr, _amount, _enchants, _lore, shot
                                             );
                                          }
                                       ),
                                    1500L,
                                    TimeUnit.MILLISECONDS
                                 );
                           }

                           this.snipeHistory
                              .add(0, new AutoMarketController.SnipeEntry(this.lastMatchedItemName, this.lastMatchedPriceDouble, this.lastMatchedAmount));
                           if (this.snipeHistory.size() > 5) {
                              this.snipeHistory.remove(5);
                           }

                           AutoMarketHistoryManager.getInstance()
                              .addSnipeEntry(
                                 this.lastMatchedItemName,
                                 this.lastMatchedPriceDouble,
                                 this.lastMatchedAmount,
                                 this.lastMatchedItemStack,
                                 ScoreboardUtility.getFormattedBalance()
                              );
                           if (this.autoSellController != null
                              && this.entries != null
                              && !this.autoSellController.isMarketLimitReached()
                              && this.autoSellController.hasItemsToSell(this.entries)) {
                              this.autoSellController.startPause();
                              this.closeScreen();
                           }
                        }
                     } else {
                        String noMoneyMsg = Localizator.translate(
                           "modules.notifications.auto_market.no_money", this.lastMatchedItemName != null ? this.lastMatchedItemName : "???"
                        );
                        this.sendFeedback("§c" + noMoneyMsg);
                        if (this.lastMatchedItemName != null && !this.lastMatchedItemName.isEmpty()) {
                           this.markItemTooExpensive(this.lastMatchedItemStack.getName().getString(), this.lastMatchedPriceDouble);
                           this.sendFeedback("§e[Lock 120s] " + this.lastMatchedItemName + " (" + (int)this.lastMatchedPriceDouble + "$)");
                        }

                        if (this.webhookUrl != null && !this.webhookUrl.isEmpty()) {
                           String serverAddr = this.mc.getCurrentServerEntry() != null ? this.mc.getCurrentServerEntry().address : "local";
                           DiscordWebhook.sendErrorNotification(this.webhookUrl, noMoneyMsg, serverAddr, this.lastMatchedItemName, this.lastMatchedPrice);
                        }

                        this.purchaseGeneration.incrementAndGet();
                        this.isThreadedBuyActive = false;
                        this.isThreadedInitialClickActive = false;
                        this.waitingForConfirmMsg = false;
                        this.purchasePending = false;
                        this.isInsideConfirmScreen = this.mc.player != null
                           && this.mc.player.currentScreenHandler != null
                           && this.mc.player.currentScreenHandler.syncId != this.lastSyncIdWhenBought;
                        this.buyingStartTime = 0L;
                        this.confirmClickCount = 0;
                        this.sortingPauseUntil = 0L;
                        this.currentMatches.clear();
                        this.lastActionMs = now;
                        this.lastClickMs = now;
                        this.refreshBlockedUntil = now + this.refreshDelayMs;
                        this.idleMarketSinceMs = now;
                        this.buyLock.set(false);
                        this.buyingItem = false;
                     }
                  } else {
                     this.sortingPauseUntil = now + 2000L;
                     if (this.lastMatchedSlotId != -1) {
                        this.invalidSlots.put(this.lastMatchedSlotId, now + 10000L);
                     }

                     this.consecutivePurchaseFailures++;
                     this.buyingItem = false;
                     this.purchasePending = false;
                     this.buyLock.set(false);
                     this.waitingForConfirmMsg = false;
                     this.isInsideConfirmScreen = false;
                     String msgStr = Localizator.translate("modules.notifications.auto_market.already_sold");
                     this.sendFeedback("§c" + msgStr + " (Fail " + this.consecutivePurchaseFailures + "/3)");
                     if (this.consecutivePurchaseFailures >= 3) {
                        this.sendFeedback("§cToo many failures! Hard restarting market...");
                        this.consecutivePurchaseFailures = 0;
                        this.restartScan(now, 500, true);
                     } else {
                        this.refreshBlockedUntil = now + 10L;
                        this.currentMatches.clear();
                        this.lastActionMs = now - this.refreshDelayMs;
                     }
                  }
               }
            }
         }
      }
   }

   private String Local_translate_bought(String name, String price) {
      try {
         return Localizator.translate("modules.notifications.auto_market.bought", name, price);
      } catch (Exception var4) {
         return "Zakupiono " + name + " za " + price;
      }
   }

   public void setPauseGate(BooleanSupplier gate) {
      this.pauseGate = gate == null ? () -> false : gate;
   }

   public void onTick() {
      if (this.active) {
         if (!this.pauseGate.getAsBoolean()) {
            long now = System.currentTimeMillis();
            if (this.autoSellController == null || this.entries == null || !this.autoSellController.onTick(this.entries)) {
               if (this.isRestarting) {
                  long delay = this.restartDelayMs + this.extraRestartDelay;
                  if (now - this.restartStartTime > delay && now > this.lastActionMs) {
                     this.isRestarting = false;
                     this.buyingItem = false;
                     this.waitingForConfirmMsg = false;
                     this.purchasePending = false;
                     if (this.active) {
                        this.sendMarketCommand();
                        this.waitingForMarketOpen = true;
                        this.lastOpenAttemptMs = now;
                        this.openAttemptsLeft = 3;
                     }
                  }
               } else {
                  if (this.waitingForMarketOpen && MinecraftClient.getInstance().currentScreen == null && now - this.lastOpenAttemptMs > 2800L) {
                     if (this.openAttemptsLeft > 0) {
                        this.openAttemptsLeft--;
                        this.lastOpenAttemptMs = now;
                        this.sendMarketCommand();
                     } else {
                        this.waitingForMarketOpen = false;
                        this.sendFeedback("§cNie udało się otworzyć rynku — hard restart!");
                        this.lastFrozenCheckMs = now;
                        this.restartScan(now, 2000, true);
                     }
                  }

                  if (!this.isRestarting
                     && !this.waitingForMarketOpen
                     && !this.buyingItem
                     && !this.purchasePending
                     && MinecraftClient.getInstance().currentScreen != null
                     && this.lastActionMs > 0L
                     && now - this.lastActionMs > 7000L
                     && now - this.lastFrozenCheckMs > 7000L) {
                     this.lastFrozenCheckMs = now;
                     this.sendFeedback("§c[Watchdog] Ekran zamrożony — force restart!");
                     this.restartScan(now, 500, true);
                  }
               }
            }
         }
      }
   }

   public void restartScan(long now) {
      this.restartScan(now, 0, false);
   }

   private void restartScan(long now, int extraDelay) {
      this.restartScan(now, extraDelay, false);
   }

   public void restartScan(long now, int extraDelay, boolean forceHard) {
      if (!this.isRestarting) {
         this.isRestarting = true;
         this.purchaseGeneration.incrementAndGet();
         this.isThreadedBuyActive = false;
         this.isThreadedInitialClickActive = false;
         this.stopThreadedScanner();
         this.currentMatches.clear();
         this.restartStartTime = now;
         this.extraRestartDelay = extraDelay;
         this.buyingItem = false;
         this.purchasePending = false;
         this.buyLock.set(false);
         this.waitingForConfirmMsg = false;
         this.isInsideConfirmScreen = false;
         this.sortingConfirmed = this.minestarMode || this.rapyMode;
         this.sortingPauseUntil = !this.minestarMode && !this.rapyMode ? now + (this.isAnarchia ? 2000 : 500) : 0L;
         this.lastActionMs = now + extraDelay;
         this.lastPageSignature = "";
         this.idleMarketSignature = "";
         this.idleMarketSinceMs = 0L;
         this.refreshBlockedUntil = 0L;
         this.modeFirstScanWindowUntil = 0L;
         String msg = forceHard
            ? Localizator.translate("modules.notifications.auto_market.force_restart")
            : Localizator.translate("modules.notifications.auto_market.restart");
         this.sendFeedback("§e" + msg);
         MinecraftClient.getInstance().execute(() -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player != null && client.currentScreen != null) {
               client.player.closeHandledScreen();
               client.setScreen(null);
            }
         });
      }
   }

   public void startThreadedScanner(ScreenHandler handler) {
      this.stopThreadedScanner();
      int syncId = handler.syncId;
      this.SCAN_FUTURE = this.SCHEDULER
         .scheduleWithFixedDelay(
            () -> {
               try {
                  if (!this.active || this.isRestarting || this.mc.player == null) {
                     return;
                  }

                  int emptySlots = 0;
                  PlayerInventory inv = this.mc.player.getInventory();

                  for (int i = 0; i < 36; i++) {
                     if (inv.getStack(i).isEmpty()) {
                        emptySlots++;
                     }
                  }

                  if (emptySlots < 1) {
                     this.active = false;
                     return;
                  }

                  ScreenHandler currentHandler = this.mc.player.currentScreenHandler;
                  if (currentHandler == null || currentHandler.syncId != syncId) {
                     return;
                  }

                  if (this.buyingItem || this.purchasePending) {
                     return;
                  }

                  long now = System.currentTimeMillis();
                  if (this.minestarMode || this.rapyMode) {
                     this.sortingConfirmed = true;
                     this.sortingPauseUntil = 0L;
                  }

                  if (!this.sortingConfirmed && !this.minestarMode && !this.rapyMode
                     || !this.minestarMode && !this.rapyMode && now < this.sortingPauseUntil
                     || this.isInsideConfirmScreen) {
                     return;
                  }

                  if (now < this.serverCooldownUntil) {
                     return;
                  }

                  List<Slot> slots = null;
                  if (currentHandler instanceof ScreenHandlerAccessor accessor) {
                     slots = accessor.getSlots();
                  }

                  if (slots == null) {
                     return;
                  }

                  this.invalidSlots.entrySet().removeIf(ex -> now > (Long)ex.getValue());
                  this.currentMatches.clear();
                  boolean matchFoundThisTick = false;

                  for (int ix = 0; ix < Math.min(slots.size(), 45); ix++) {
                     if (this.isOfferSlot(ix)) {
                        long invalidUntil = this.invalidSlots.getOrDefault(ix, 0L);
                        if (now >= invalidUntil) {
                           Slot slot = slots.get(ix);
                           if (slot != null && slot.hasStack()) {
                              AutoMarketScanner.ScanResult result = this.scanner.evaluateSlot(slot, this.entryMap, false);
                              if (result.matched
                                 && !this.isItemPurchasedRecent(slot.id)
                                 && !this.isItemTooExpensive(slot.getStack().getName().getString(), result.foundPrice)) {
                                 matchFoundThisTick = true;
                                 this.currentMatches.add(slot.id);
                                 if (this.buyLock.compareAndSet(false, true)) {
                                    AutoMarketScanner.ScanResult verify = this.scanner.evaluateSlot(slot, this.entryMap, false);
                                    if (verify.matched
                                       && this.active
                                       && !this.isRestarting
                                       && !this.purchasePending
                                       && !this.buyingItem
                                       && !this.isItemTooExpensive(slot.getStack().getName().getString(), verify.foundPrice)) {
                                       this.buyingItem = true;
                                       long generation = this.purchaseGeneration.incrementAndGet();
                                       this.buyingStartTime = System.currentTimeMillis();
                                       this.lastMatchedSlotId = slot.id;
                                       this.markItemPurchasedRecent(slot.id);
                                       double foundPrice = verify.foundPrice;
                                       PriceEntry matchedEntryObj = verify.entry;
                                       this.mc
                                          .execute(
                                             () -> {
                                                if (generation == this.purchaseGeneration.get() && this.active && !this.isRestarting && this.buyingItem) {
                                                   if (this.mc.player != null && this.mc.player.currentScreenHandler == currentHandler) {
                                                      AutoMarketScanner.ScanResult latest = this.scanner.evaluateSlot(slot, this.entryMap, false);
                                                      if (latest.matched
                                                         && latest.entry == matchedEntryObj
                                                         && Double.compare(latest.foundPrice, foundPrice) == 0
                                                         && !this.isItemTooExpensive(slot.getStack().getName().getString(), latest.foundPrice)) {
                                                         this.executePurchase(slot, foundPrice, matchedEntryObj, syncId);
                                                         this.logOfferLatency(slot.id, "skaner");
                                                         this.clickOffer(currentHandler, syncId, slot.id);
                                                      } else {
                                                         this.currentMatches.clear();
                                                         this.buyingItem = false;
                                                         this.buyLock.set(false);
                                                      }
                                                   } else {
                                                      this.buyingItem = false;
                                                      this.buyLock.set(false);
                                                   }
                                                }
                                             }
                                          );
                                       break;
                                    }

                                    this.buyLock.set(false);
                                 }
                              }
                           }
                        }
                     }
                  }

                  if (!matchFoundThisTick
                     && !this.buyingItem
                     && !this.purchasePending
                     && this.aggressiveMode
                     && !this.rapyMode
                     && !this.minestarMode
                     && now > this.refreshBlockedUntil
                     && now - this.lastActionMs > this.refreshDelayMs
                     && now >= this.serverCooldownUntil) {
                     this.sendClickPacket(syncId, this.refreshSlot, 1);
                     this.lastActionMs = now;
                  }
               } catch (Exception var22) {
                  BKClientInit.LOGGER.error("AutoMarket scanner iteration failed", var22);
               }
            },
            0L,
            5L,
            TimeUnit.MILLISECONDS
         );
   }

   public void stopThreadedScanner() {
      if (this.SCAN_FUTURE != null) {
         this.SCAN_FUTURE.cancel(false);
         this.SCAN_FUTURE = null;
      }
   }

   public void shutdown() {
      this.active = false;
      this.stopThreadedScanner();
      this.SCHEDULER.shutdownNow();
   }

   private void captureMatchedDetails(ItemStack stack) {
      try {
         StringBuilder loreBuilder = new StringBuilder();
         LoreComponent lore = (LoreComponent)stack.get(DataComponentTypes.field_49632);
         if (lore != null) {
            for (Text line : lore.comp_2400()) {
               String str = line.getString();
               String cleanStr = str.toLowerCase();
               if (!cleanStr.contains("wystawi")
                  && !cleanStr.contains("cena")
                  && !cleanStr.contains("kliknij")
                  && !cleanStr.contains("koszt")
                  && !cleanStr.contains("wygaś")
                  && !cleanStr.contains("seller")
                  && !cleanStr.contains("price")
                  && !cleanStr.contains("click")
                  && !cleanStr.contains("expired")
                  && !cleanStr.contains("sprzedaj")) {
                  if (loreBuilder.length() > 0) {
                     loreBuilder.append("\n");
                  }

                  loreBuilder.append(str);
               }
            }
         }

         this.lastMatchedLore = loreBuilder.toString();
         StringBuilder enchantsBuilder = new StringBuilder();
         ItemEnchantmentsComponent enchs = (ItemEnchantmentsComponent)stack.get(DataComponentTypes.field_49633);
         if (enchs != null) {
            for (Entry<RegistryEntry<Enchantment>> e : enchs.getEnchantmentEntries()) {
               String name = ((Enchantment)((RegistryEntry)e.getKey()).comp_349()).comp_2686().getString();
               int lvl = e.getIntValue();
               if (enchantsBuilder.length() > 0) {
                  enchantsBuilder.append(", ");
               }

               enchantsBuilder.append(name).append(" ").append(lvl);
            }
         }

         this.lastMatchedEnchants = enchantsBuilder.toString();
      } catch (Exception var10) {
         var10.printStackTrace();
      }
   }

   private void sendClickPacket(int syncId, int slotId, int button) {
      if (!AutoLeave.isStashing() && this.active) {
         if (this.mc.player != null && this.mc.player.networkHandler != null && this.mc.player.currentScreenHandler != null) {
            int revision = 0;
            if (this.mc.player.currentScreenHandler instanceof ScreenHandlerAccessor accessor) {
               revision = accessor.getRevision();
            }

            this.mc
               .player
               .networkHandler
               .sendPacket(new ClickSlotC2SPacket(syncId, revision, slotId, button, SlotActionType.PICKUP, ItemStack.EMPTY, new Int2ObjectOpenHashMap()));
         }
      }
   }

   private void startThreadedInitialClick(int syncId, int slotId, int intervalMs, String expectedItemName) {
      long generation = this.purchaseGeneration.get();
      double expectedPrice = this.lastMatchedPriceDouble;
      this.isThreadedInitialClickActive = true;
      this.SCHEDULER
         .submit(
            () -> {
               try {
                  while (
                     generation == this.purchaseGeneration.get()
                        && this.active
                        && this.buyingItem
                        && !this.isInsideConfirmScreen
                        && !this.isItemTooExpensive(expectedItemName, expectedPrice)
                        && this.mc.player != null
                  ) {
                     ScreenHandler handler = this.mc.player.currentScreenHandler;
                     if (handler != null && handler.syncId == syncId) {
                        Slot slot = handler.getSlot(slotId);
                        if (slot != null && slot.hasStack() && slot.getStack().getName().getString().equals(expectedItemName)) {
                           this.sendClickPacket(syncId, slotId, 0);
                           Thread.sleep(intervalMs);
                           continue;
                        }
                     }
                     break;
                  }
               } catch (InterruptedException var14) {
                  Thread.currentThread().interrupt();
               } finally {
                  if (generation == this.purchaseGeneration.get()) {
                     this.isThreadedInitialClickActive = false;
                  }
               }
            }
         );
   }

   private void startInitialClickFallback(int syncId, int slotId, String expectedItemName) {
      long generation = this.purchaseGeneration.get();
      double expectedPrice = this.lastMatchedPriceDouble;
      this.SCHEDULER
         .schedule(
            () -> this.mc
               .execute(
                  () -> {
                     if (generation == this.purchaseGeneration.get()
                        && !this.isItemTooExpensive(expectedItemName, expectedPrice)
                        && this.active
                        && this.buyingItem
                        && !this.isInsideConfirmScreen
                        && this.mc.player != null
                        && this.mc.interactionManager != null) {
                        ScreenHandler handler = this.mc.player.currentScreenHandler;
                        if (handler != null && handler.syncId == syncId) {
                           Slot slot;
                           try {
                              slot = handler.getSlot(slotId);
                           } catch (Exception var11) {
                              return;
                           }

                           if (slot != null && slot.hasStack()) {
                              if (slot.getStack().getName().getString().equals(expectedItemName)) {
                                 this.clickSlot(handler, slotId, 0);
                              }
                           }
                        }
                     }
                  }
               ),
            120L,
            TimeUnit.MILLISECONDS
         );
   }

   private void startThreadedBuy(int syncId, int fallbackSlotId, int delay) {
      long generation = this.purchaseGeneration.get();
      this.isThreadedBuyActive = true;
      this.SCHEDULER.submit(() -> {
         try {
            long start = System.currentTimeMillis();

            while (generation == this.purchaseGeneration.get() && this.active && this.buyingItem && System.currentTimeMillis() - start < 4000L) {
               if (this.mc.player != null && this.mc.player.currentScreenHandler != null && this.mc.player.currentScreenHandler.syncId == syncId) {
                  this.logConfirmLatency("watek");
                  this.sendClickPacket(syncId, fallbackSlotId, 0);
               }

               Thread.sleep(delay > 0 ? delay : 20L);
            }
         } catch (InterruptedException var11) {
            Thread.currentThread().interrupt();
         } finally {
            if (generation == this.purchaseGeneration.get()) {
               this.isThreadedBuyActive = false;
            }
         }
      });
   }

   public void onScreenClosed() {
      this.stopThreadedScanner();
      this.marketContinuousOpenTime = 0L;
      this.marketFirstSeenTime = 0L;
      this.isInsideConfirmScreen = false;
   }

   private void clickSlot(ScreenHandler handler, int slotId, int button) {
      if (this.mc.player != null && this.mc.interactionManager != null) {
         this.mc.interactionManager.clickSlot(handler.syncId, slotId, button, SlotActionType.PICKUP, this.mc.player);
      }
   }

   private Slot findSlot(List<Slot> slots, int id) {
      for (Slot s : slots) {
         if (s.id == id) {
            return s;
         }
      }

      return null;
   }

   public void forceMarketOpen() {
      if (this.active) {
         this.sortingConfirmed = false;
         String cmd = this.isAnarchia ? "ah" : this.marketCommand;
         if (this.mc.player != null) {
            this.mc.player.networkHandler.sendChatCommand(cmd.replace("/", ""));
         }
      }
   }

   private void sendMarketCommand() {
      if (this.mc.player != null && this.mc.player.networkHandler != null) {
         String cmd = this.marketCommand;
         if (cmd.startsWith("/")) {
            cmd = cmd.substring(1);
         }

         this.mc.player.networkHandler.sendChatCommand(cmd);
      }
   }

   private void closeScreen() {
      this.mc.execute(() -> {
         if (this.mc.player != null) {
            if (this.mc.player.networkHandler != null && this.mc.player.currentScreenHandler != null) {
               this.mc.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(this.mc.player.currentScreenHandler.syncId));
            }

            this.mc.player.closeHandledScreen();
            if (this.mc.currentScreen != null) {
               this.mc.setScreen(null);
            }
         }
      });
   }

   private boolean isItemPurchasedRecent(int slotId) {
      Long expiry = this.purchasedCache.get(slotId);
      if (expiry != null) {
         if (System.currentTimeMillis() < expiry) {
            return true;
         }

         this.purchasedCache.remove(slotId);
      }

      return false;
   }

   private void markItemPurchasedRecent(int slotId) {
      this.purchasedCache.put(slotId, System.currentTimeMillis() + 2000L);
   }

   private boolean isItemTooExpensive(String name, double price) {
      String key = name + ":" + (int)price;
      Long expiry = this.tooExpensiveCache.get(key);
      if (expiry != null) {
         if (System.currentTimeMillis() < expiry) {
            return true;
         }

         this.tooExpensiveCache.remove(key);
      }

      return false;
   }

   private void markItemTooExpensive(String name, double price) {
      String key = name + ":" + (int)price;
      this.tooExpensiveCache.put(key, System.currentTimeMillis() + 120000L);
   }

   private boolean confirmKeywordsDetected(ScreenHandler handler) {
      if (handler == null) {
         return false;
      } else {
         String title = "";
         if (this.mc.isOnThread() && this.mc.currentScreen != null) {
            title = this.mc.currentScreen.getTitle().getString().toLowerCase();
         }

         return this.findConfirmSlotID(handler.slots, title) != -1;
      }
   }

   private int findConfirmSlotID(List<Slot> slots, String title) {
      long now = System.currentTimeMillis();

      for (int i = 0; i < Math.min(slots.size(), 54); i++) {
         Slot s = slots.get(i);
         if (s != null && s.hasStack()) {
            long invalidUntil = this.invalidSlots.getOrDefault(i, 0L);
            if (now >= invalidUntil) {
               ItemStack stack = s.getStack();
               String name = stack.getName().getString().toLowerCase();

               List<Text> tooltip;
               try {
                  tooltip = stack.getTooltip(TooltipContext.DEFAULT, null, TooltipType.BASIC);
               } catch (Exception var16) {
                  continue;
               }

               boolean hasSellerLore = false;

               for (Text t : tooltip) {
                  String line = t.getString().toLowerCase();
                  if (line.contains("wystawi") || line.contains("seller")) {
                     hasSellerLore = true;
                     break;
                  }
               }

               if (!hasSellerLore) {
                  boolean isConfirm = this.confirmItemName != null && !this.confirmItemName.isEmpty()
                     ? name.contains(this.confirmItemName.toLowerCase())
                     : name.contains(XSK.KW_POTWIERDZ1)
                        || name.contains(XSK.KW_POTWIERDZ2)
                        || name.contains(XSK.KW_CONFIRM)
                        || name.contains(XSK.KW_ZAKUP)
                        || name.contains(XSK.KW_POTWIERDZANIE)
                        || name.contains(XSK.KW_NA_PEWNO)
                        || name.contains(XSK.KW_SURE)
                        || title.contains("zakup") && name.contains("produkt");
                  if (isConfirm) {
                     return i;
                  }
               }
            }
         }
      }

      return -1;
   }

   private static String sortIconSignature(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         StringBuilder sb = new StringBuilder(stack.getItem().toString());
         LoreComponent lore = (LoreComponent)stack.get(DataComponentTypes.field_49632);
         if (lore != null) {
            for (Text line : lore.comp_2400()) {
               sb.append('|').append(line.toString());
            }
         }

         return sb.toString();
      } else {
         return "";
      }
   }

   private static int anarchiaSortState(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         LoreComponent lore = (LoreComponent)stack.get(DataComponentTypes.field_49632);
         if (lore != null && lore.comp_2400() != null) {
            String kw = XSK.KW_NAJNOWSZE.toLowerCase();

            for (Text line : lore.comp_2400()) {
               if (line.getString().toLowerCase().contains(kw)) {
                  String tree = line.toString().toLowerCase();
                  if (!tree.contains("yellow") && !tree.contains("gold") && !tree.contains("ffff55") && !tree.contains("ffaa00")) {
                     String raw = ItemStackExtractor.toLegacy(line).toLowerCase();
                     return !raw.contains("§e") && !raw.contains("§6") ? 0 : 1;
                  }

                  return 1;
               }
            }

            return -1;
         } else {
            return -1;
         }
      } else {
         return -1;
      }
   }

   private boolean isNajnowszeSelected(ItemStack stack, String keyword) {
      if (stack != null && !stack.isEmpty()) {
         String kw = keyword.toLowerCase();
         LoreComponent loreComponent = (LoreComponent)stack.get(DataComponentTypes.field_49632);
         if (loreComponent != null && loreComponent.comp_2400() != null && !loreComponent.comp_2400().isEmpty()) {
            for (Text line : loreComponent.comp_2400()) {
               String text = line.getString().toLowerCase();
               if (text.contains(kw) || text.contains(XSK.SORT_KW_NOWSZE)) {
                  Style style = line.getStyle();
                  if (style != null && style.getColor() != null) {
                     String colorStr = style.getColor().toString().toLowerCase();
                     if (colorStr.contains("yellow") || colorStr.contains("gold") || colorStr.contains("ffff55") || colorStr.contains("ffaa00")) {
                        return true;
                     }
                  }

                  for (Text sibling : line.getSiblings()) {
                     String sibText = sibling.getString().toLowerCase();
                     Style sibStyle = sibling.getStyle();
                     if ((sibText.contains(kw) || sibText.contains(XSK.SORT_KW_NOWSZE) || sibText.contains("➤") || sibText.contains("»"))
                        && sibStyle != null
                        && sibStyle.getColor() != null) {
                        String sibColor = sibStyle.getColor().toString().toLowerCase();
                        if (sibColor.contains("yellow") || sibColor.contains("gold") || sibColor.contains("ffff55") || sibColor.contains("ffaa00")) {
                           return true;
                        }
                     }
                  }

                  String rawLine = ItemStackExtractor.toLegacy(line).toLowerCase();
                  if (rawLine.contains("§e") || rawLine.contains("§6")) {
                     return true;
                  }
               }
            }

            return false;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private String buildPageSignature(List<Slot> slots) {
      if (slots == null) {
         return "";
      } else {
         StringBuilder sb = new StringBuilder();

         for (int i = 0; i < Math.min(slots.size(), 45); i++) {
            Slot s = slots.get(i);
            if (s != null && !s.getStack().isEmpty()) {
               sb.append(s.getStack().getName().getString());
            }

            sb.append("|");
         }

         return sb.toString();
      }
   }

   private int[] extractPageNumbers(String text) {
      if (text == null) {
         return null;
      } else {
         Matcher m = PAGE_PATTERN.matcher(text);
         if (m.find()) {
            try {
               return new int[]{Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))};
            } catch (Exception var4) {
               return null;
            }
         } else {
            return null;
         }
      }
   }

   private static String formatPrice(double price) {
      if (price >= 1000000.0) {
         return String.format("%.1fM", price / 1000000.0);
      } else {
         return price >= 1000.0 ? String.format("%.1fk", price / 1000.0) : String.valueOf((int)price);
      }
   }

   public void sendFeedback(String msg) {
      if (this.mc.player != null) {
         String prefix = "§8[§2B§aK §fClient§8] ";
         this.mc.player.sendMessage(Text.literal(prefix + msg), false);
      }
   }

   private void reset() {
      this.purchaseGeneration.incrementAndGet();
      this.active = false;
      this.buyingItem = false;
      this.purchasePending = false;
      this.buyLock.set(false);
      this.isRestarting = false;
      this.isInsideConfirmScreen = false;
      this.buyingStartTime = 0L;
      this.startBuyTitle = "";
      this.lastActionMs = 0L;
      this.lastClickMs = 0L;
      this.lastPageSignature = "";
      this.idleMarketSignature = "";
      this.idleMarketSinceMs = 0L;
      this.lastIdleMarketResetMs = 0L;
      this.waitingForConfirmMsg = false;
      this.confirmClickCount = 0;
      this.lastMatchedItemName = "";
      this.lastMatchedPrice = "";
      this.lastMatchedPriceDouble = 0.0;
      this.lastMatchedSlotId = -1;
      this.lastMatchedAmount = 0;
      this.marketFirstSeenTime = 0L;
      this.marketContinuousOpenTime = 0L;
      this.marketDetectedLogged = false;
      this.lastSyncId = -1L;
      this.lastSyncIdWhenBought = -1;
      this.screenFirstSeenTime = 0L;
      this.sortingConfirmed = this.minestarMode || this.rapyMode;
      this.sortingPauseUntil = 0L;
      this.waitingForMarketOpen = false;
      this.openAttemptsLeft = 0;
      this.lastOpenAttemptMs = 0L;
      this.lastFrozenCheckMs = 0L;
      this.initialScanPauseUntil = 0L;
      this.modeFirstScanWindowUntil = 0L;
      this.extraRestartDelay = 0;
      this.refreshBlockedUntil = 0L;
      this.minestarOnNextPage = true;
      this.tooExpensiveCache.clear();
      this.currentMatches.clear();
      this.isThreadedBuyActive = false;
      this.isThreadedInitialClickActive = false;
      this.lastKnownItem = "None";
      this.lastKnownPrice = "---";
      this.consecutivePurchaseFailures = 0;
      this.stopThreadedScanner();
   }

   public void resetSessionStats() {
      AutoMarketHistoryManager.getInstance().resetStats();
      this.snipeHistory.clear();
      if (this.autoSellController != null) {
         this.autoSellController.resetSessionStats();
      }
   }

   public static class SnipeEntry {
      public final String name;
      public final double price;
      public final int count;
      public final long timestamp;

      public SnipeEntry(String name, double price, int count) {
         this.name = name;
         this.price = price;
         this.count = count;
         this.timestamp = System.currentTimeMillis();
      }
   }
}
