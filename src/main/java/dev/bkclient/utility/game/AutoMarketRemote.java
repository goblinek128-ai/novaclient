package dev.bkclient.utility.game;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.bkclient.BKClientInit;
import dev.bkclient.systems.file.FileManager;
import dev.bkclient.systems.modules.modules.bkmods.AutoMarket;
import dev.bkclient.systems.setting.settings.SliderSetting;
import dev.bkclient.utility.concurrent.ClientTaskGate;
import dev.bkclient.utility.network.LimitedStringBodySubscriber;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

public final class AutoMarketRemote {
   private static final URI ENDPOINT = URI.create("https://bkubiak.dev/mods/api/client/automarket");
   private static final Path FILE = FileManager.DIRECTORY.toPath().resolve("market-link-private.json");
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5L)).build();
   private static volatile AutoMarketRemote.Link link;
   private static volatile String status = "Not linked";
   private static boolean started;
   private static volatile boolean stopped;
   private static ScheduledExecutorService scheduler;
   private static final ClientTaskGate CLIENT_TASK = new ClientTaskGate();
   private static long applied;
   private static String error = "";
   private static AutoMarketRemote.Link activeLink;
   private static AutoMarketRemote.Link notifiedLink;

   public static synchronized void start() {
      if (!started) {
         started = true;

         try {
            if (Files.exists(FILE)) {
               JsonObject saved = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
               String token = saved.get("token").getAsString();
               String id = saved.get("installation").getAsString();
               if (token.matches("[a-f0-9]{64}") && id.matches("[a-f0-9-]{36}")) {
                  link = new AutoMarketRemote.Link(token, id);
               }
            }
         } catch (Exception var3) {
            status = "Link could not be loaded; link again";
         }

         scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "bkclient-market-link");
            t.setDaemon(true);
            return t;
         });
         scheduler.scheduleWithFixedDelay(AutoMarketRemote::poll, 1L, 1L, TimeUnit.SECONDS);
      }
   }

   public static synchronized void shutdown() {
      stopped = true;
      CLIENT_TASK.cancel();
      if (scheduler != null) {
         scheduler.shutdownNow();
      }

      scheduler = null;
      HTTP.shutdownNow();
      link = null;
      notifiedLink = null;
      activeLink = null;
   }

   private static <T> T onClient(Supplier<T> work) throws Exception {
      CompletableFuture<T> task = CLIENT_TASK.submit(MinecraftClient.getInstance()::execute, () -> {
         if (stopped) {
            throw new CancellationException();
         } else {
            return work.get();
         }
      });

      try {
         return task.get(5L, TimeUnit.SECONDS);
      } catch (Exception var3) {
         task.cancel(false);
         throw var3;
      }
   }

   public static void command(String value) {
      try {
         if (value.equalsIgnoreCase("status")) {
            MessageUtility.info(Text.of("AutoMarket: " + status));
            return;
         }

         if (value.equalsIgnoreCase("off")) {
            link = null;
            Files.deleteIfExists(FILE);
            status = "Disconnected";
            MessageUtility.info(Text.of("AutoMarket website control disconnected."));
            return;
         }

         if (!value.matches("[a-f0-9]{64}")) {
            MessageUtility.error(Text.of("Use .marketlink <key from website>, status or off."));
            return;
         }

         AutoMarketRemote.Link next = new AutoMarketRemote.Link(value, UUID.randomUUID().toString());
         if (link != null && link.token.equals(value)) {
            next = link;
         }

         JsonObject saved = new JsonObject();
         saved.addProperty("token", next.token);
         saved.addProperty("installation", next.installation);
         Files.createDirectories(FILE.getParent());
         Path tmp = FILE.resolveSibling(FILE.getFileName() + ".tmp");
         Files.writeString(tmp, saved.toString());
         Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
         link = next;
         status = "Connecting";
         MessageUtility.info(Text.of("Connecting AutoMarket to the website…"));
      } catch (Exception var4) {
         MessageUtility.error(Text.of("Could not save the AutoMarket link."));
      }
   }

   private static Map<String, SliderSetting> settings(AutoMarket m) {
      return Map.of(
         "refreshRate",
         m.refreshRate,
         "confirmDelay",
         m.confirmDelay,
         "restartDelay",
         m.restartDelay,
         "sellInterval",
         m.sellInterval,
         "sellTax",
         m.sellTax,
         "reconnectDelay",
         m.reconnectDelay
      );
   }

   private static void poll() {
      AutoMarketRemote.Link current = link;
      if (current != null && !stopped) {
         if (activeLink != current) {
            activeLink = current;
            applied = 0L;
            error = "";
         }

         try {
            MinecraftClient mc = MinecraftClient.getInstance();
            JsonObject body = onClient(() -> {
               AutoMarket m = BKClientInit.getInstance().getModuleManager().getModule(AutoMarket.class);
               if (link == current && m != null && !m.isLoading() && !m.isLoadingProfile()) {
                  JsonObject b = new JsonObject();
                  JsonObject valuesx = new JsonObject();
                  settings(m).forEach((key, setting) -> valuesx.addProperty(key, Math.round(setting.getCurrentValue() * 1000.0) / 1000.0));
                  b.add("state", valuesx);
                  b.addProperty("profile", m.getActiveProfile());
                  b.addProperty("installation", current.installation);
                  b.addProperty("applied", applied);
                  b.addProperty("error", error);
                  return b;
               } else {
                  return null;
               }
            });
            if (body == null || link != current) {
               return;
            }

            HttpRequest request = HttpRequest.newBuilder(ENDPOINT)
               .timeout(Duration.ofSeconds(5L))
               .header("Authorization", "Bearer " + current.token)
               .header("Content-Type", "application/json")
               .POST(BodyPublishers.ofString(body.toString()))
               .build();
            HttpResponse<String> response = HTTP.send(request, info -> new LimitedStringBodySubscriber(8192L));
            if (link != current) {
               return;
            }

            if (response.statusCode() == 401) {
               link = null;
               status = "Key revoked or already bound; create a new link";
               mc.execute(() -> MessageUtility.error(Text.of("AutoMarket: " + status)));
               return;
            }

            if (response.statusCode() != 200) {
               throw new IllegalStateException("HTTP failure");
            }

            if (response.body().length() > 8192) {
               throw new IllegalStateException("Response too large");
            }

            JsonObject result = JsonParser.parseString(response.body()).getAsJsonObject();
            long revision = result.get("revision").getAsLong();
            String profile = result.get("profile").getAsString();
            JsonObject values = result.getAsJsonObject("values");
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(4L);
            Boolean done = onClient(
               () -> {
                  AutoMarket m = BKClientInit.getInstance().getModuleManager().getModule(AutoMarket.class);
                  if (link == current
                     && System.nanoTime() <= deadline
                     && !m.isLoading()
                     && !m.isLoadingProfile()
                     && profile.equals(m.getActiveProfile())
                     && profile.equals(body.get("profile").getAsString())) {
                     Map<String, SliderSetting> allowed = settings(m);

                     for (Entry<String, JsonElement> entry : values.entrySet()) {
                        SliderSetting setting = allowed.get(entry.getKey());
                        if (setting != null && entry.getValue().isJsonPrimitive() && entry.getValue().getAsJsonPrimitive().isNumber()) {
                           float v = entry.getValue().getAsFloat();
                           if (Float.isFinite(v) && !(v < setting.getMin()) && !(v > setting.getMax())) {
                              continue;
                           }

                           throw new IllegalArgumentException("Invalid range");
                        }

                        throw new IllegalArgumentException("Unknown setting");
                     }

                     if (revision > applied && !values.isEmpty()) {
                        values.entrySet().forEach(entryx -> allowed.get(entryx.getKey()).setCurrentValue(((JsonElement)entryx.getValue()).getAsFloat()));
                        m.syncControllersConfig();
                        m.getConfigManager().save(m.getActiveProfile());
                     }

                     return true;
                  } else {
                     return false;
                  }
               }
            );
            if (done) {
               applied = revision;
               error = "";
            }

            if (notifiedLink != current) {
               notifiedLink = current;
               mc.execute(() -> MessageUtility.info(Text.of("AutoMarket connected to the website.")));
            }

            status = "Connected";
         } catch (Exception var13) {
            status = "Connection interrupted; retrying";
            error = "Client could not confirm settings";
         }
      }
   }

   private record Link(String token, String installation) {
   }
}
