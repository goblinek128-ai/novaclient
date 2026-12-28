package pl.minebot;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * MineBot - zaznacz obszar (.mine pos1 / pos2, opcjonalnie pos3 / pos4), a bot go wykopie.
 * Klawisz Z otwiera GUI. Komendy pisane na czacie: .mine pos1 .. .mine pos4, .mine start, .mine stop
 */
public class MineBotMod implements ClientModInitializer {

    static final BlockPos[] POS = new BlockPos[4];
    static final Random RNG = new Random();
    static KeyBinding openGui;

    // --- stan koparki ---
    static boolean active = false;
    static final List<BlockPos[]> regions = new ArrayList<>(); // [min, max]
    static int regionIndex = 0;
    static BlockPos target = null;
    static int pauseTicks = 0;
    static int reactionDelay = 0;
    static boolean pausedByOther = false;
    static final java.util.Set<BlockPos> blacklist = new java.util.HashSet<>(); // bloki, ktorych sie nie da ruszyc
    static int targetTicks = 0;      // ile ticków probujemy ten sam blok
    static boolean debug = false;
    static BlockPos lastDig = null;
    static Vec3d stuckPos = null;    // pozycja z ostatniego sprawdzenia "czy sie ruszamy"
    static int stuckChecks = 0;      // ile kolejnych sprawdzen bez ruchu i bez kopania
    static BlockPos guiLook = null; // blok, na ktory patrzyles w momencie otwarcia GUI
    static double aimOffX, aimOffY, aimOffZ;

    @Override
    public void onInitializeClient() {
        openGui = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.minebot.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_Z, "category.minebot"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGui.wasPressed()) {
                if (client.currentScreen == null && client.player != null) {
                    guiLook = lookedBlock(client);
                    client.setScreen(new MineScreen());
                }
            }
            tickMiner(client);
        });

        // Po wyjsciu z serwera/swiata zawsze zatrzymaj bota i zwolnij klawisze
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            active = false;
            target = null;
            client.options.attackKey.setPressed(false);
            client.options.forwardKey.setPressed(false);
            client.options.jumpKey.setPressed(false);
        });

        // Komendy pisane z kropka, np. ".mine pos1" albo ".mine pos 1"
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            if (!message.toLowerCase().startsWith(".mine")) return true;
            handleCommand(message.substring(5).trim().toLowerCase().replace(" ", ""));
            return false;
        });
    }

    // ------------------------------------------------------------------ komendy

    static void handleCommand(String arg) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        switch (arg) {
            case "pos1", "pos2", "pos3", "pos4" -> setPos(Character.getNumericValue(arg.charAt(3)) - 1, lookedBlock(mc));
            case "start" -> start();
            case "stop" -> stop("Zatrzymano.");
            case "debug" -> { debug = !debug; msg("Debug: " + (debug ? "ON" : "OFF")); }
            case "clear" -> {
                for (int i = 0; i < 4; i++) POS[i] = null;
                msg("Wyczyszczono zaznaczenie.");
            }
            default -> msg("Uzycie: .mine pos1 | pos2 | pos3 | pos4 | start | stop | clear");
        }
    }

    /** Blok, na ktory patrzysz (zasieg 64 bloki, wiec mozna zaznaczac dalekie rogi). */
    static BlockPos lookedBlock(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return null;
        HitResult hit = mc.player.raycast(64.0, 1.0f, false);
        if (hit instanceof BlockHitResult b && b.getType() == HitResult.Type.BLOCK) return b.getBlockPos();
        return null;
    }

    static void setPos(int i, BlockPos p) {
        if (p == null) {
            msg("Patrz na blok, zeby ustawic Pos" + (i + 1) + ".");
            return;
        }
        POS[i] = p;
        msg("Pos" + (i + 1) + " = " + p.getX() + ", " + p.getY() + ", " + p.getZ());
        // Auto-start po ustawieniu pos2 (pos1+pos2)
        if (i == 1 && POS[0] != null) start();
    }

    static void start() {
        regions.clear();
        if (POS[0] != null && POS[1] != null) regions.add(box(POS[0], POS[1]));
        if (POS[2] != null && POS[3] != null) regions.add(box(POS[2], POS[3]));
        if (regions.isEmpty()) {
            msg("Najpierw zaznacz pos1 i pos2.");
            return;
        }
        String c = conflict();
        if (c != null) {
            msg("Nie startuje - koliduje z: " + c + ". Wylacz to i sprobuj ponownie.");
            return;
        }
        regionIndex = 0;
        target = null;
        blacklist.clear();
        targetTicks = 0;
        active = true;
        msg("Start! Obszarow do wykopania: " + regions.size());
    }

    static void stop(String why) {
        active = false;
        target = null;
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.options.attackKey.setPressed(false);
        mc.options.forwardKey.setPressed(false);
        mc.options.jumpKey.setPressed(false);
        msg(why);
    }

    static BlockPos[] box(BlockPos a, BlockPos b) {
        return new BlockPos[]{
                new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ())),
                new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()))};
    }

    static void msg(String s) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.sendMessage(Text.literal("§6[MineBot] §f" + s), false);
    }

    // ------------------------------------------------------------------ koparka

    static boolean minable(MinecraftClient mc, BlockPos p) {
        BlockState s = mc.world.getBlockState(p);
        return !s.isAir() && s.getFluidState().isEmpty() && s.getHardness(mc.world, p) >= 0;
    }

    static boolean inRegion(BlockPos p, BlockPos[] r) {
        return p.getX() >= r[0].getX() && p.getX() <= r[1].getX()
                && p.getY() >= r[0].getY() && p.getY() <= r[1].getY()
                && p.getZ() >= r[0].getZ() && p.getZ() <= r[1].getZ();
    }

    /**
     * Wybiera blok tak, zeby kamera kreclila sie jak najmniej:
     * 1) w zasiegu reki bierze ODSLONIETY blok o najmniejszym kacie od aktualnego celownika,
     * 2) jak nic nie ma w zasiegu - najblizszy blok z calego obszaru (bot do niego podejdzie).
     */
    static BlockPos findTarget(MinecraftClient mc, BlockPos[] r) {
        ClientPlayerEntity pl = mc.player;
        Vec3d eye = pl.getEyePos();
        Vec3d look = pl.getRotationVec(1.0f);
        final int reach = 5;
        final double maxDist = 4.1;

        BlockPos pp = pl.getBlockPos();
        int x0 = Math.max(r[0].getX(), pp.getX() - reach), x1 = Math.min(r[1].getX(), pp.getX() + reach);
        int y0 = Math.max(r[0].getY(), pp.getY() - reach), y1 = Math.min(r[1].getY(), pp.getY() + reach + 1);
        int z0 = Math.max(r[0].getZ(), pp.getZ() - reach), z1 = Math.min(r[1].getZ(), pp.getZ() + reach);

        BlockPos bestExposed = null, bestAny = null;
        double scoreExposed = -Double.MAX_VALUE, scoreAny = -Double.MAX_VALUE;
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!minable(mc, p) || blacklist.contains(p)) continue;
                    Vec3d c = Vec3d.ofCenter(p);
                    double d = eye.distanceTo(c);
                    if (d > maxDist) continue;
                    Vec3d dir = c.subtract(eye).normalize();
                    // im wiekszy iloczyn skalarny, tym mniejszy kat obrotu kamery; male kary za dystans
                    double score = dir.dotProduct(look) - d * 0.01;
                    if (score > scoreAny) { scoreAny = score; bestAny = p; }
                    if (isExposed(mc, p) && score > scoreExposed) { scoreExposed = score; bestExposed = p; }
                }
            }
        }
        if (bestExposed != null) return bestExposed;
        if (bestAny != null) return bestAny;

        // nic w zasiegu - najblizszy blok z calego obszaru
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (int x = r[0].getX(); x <= r[1].getX(); x++) {
            for (int y = r[0].getY(); y <= r[1].getY(); y++) {
                for (int z = r[0].getZ(); z <= r[1].getZ(); z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!minable(mc, p) || blacklist.contains(p)) continue;
                    double d = eye.squaredDistanceTo(Vec3d.ofCenter(p));
                    if (d < bestD) { bestD = d; best = p; }
                }
            }
        }
        return best;
    }

    /** Blok jest odsloniety, jesli ktorys sasiad nie jest pelnym blokiem. */
    static boolean isExposed(MinecraftClient mc, BlockPos p) {
        for (net.minecraft.util.math.Direction dir : net.minecraft.util.math.Direction.values()) {
            BlockPos n = p.offset(dir);
            if (!mc.world.getBlockState(n).isSolidBlock(mc.world, n)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ auto tool

    /** Wybiera z hotbara narzedzie, ktore najszybciej rozwala dany blok (lopata/kilof/siekiera...). */
    static void selectTool(MinecraftClient mc, BlockPos pos) {
        if (mc.player == null || mc.world == null) return;
        BlockState st = mc.world.getBlockState(pos);
        PlayerInventory inv = mc.player.getInventory();
        int best = inv.selectedSlot;
        float bestSpeed = toolSpeed(inv.getStack(best), st);
        for (int i = 0; i < 9; i++) {
            float sp = toolSpeed(inv.getStack(i), st);
            if (sp > bestSpeed + 0.01f) { bestSpeed = sp; best = i; }
        }
        if (best != inv.selectedSlot) inv.selectedSlot = best;
    }

    static float toolSpeed(ItemStack stack, BlockState st) {
        if (stack.isEmpty()) return 1.0f;
        // nie uzywaj narzedzia, ktore zaraz sie zepsuje
        if (stack.isDamageable() && stack.getMaxDamage() - stack.getDamage() <= 2) return 0.0f;
        return stack.getMiningSpeedMultiplier(st);
    }

    static void pickTarget(MinecraftClient mc, BlockPos p) {
        target = p;
        // losowy punkt w bloku, zeby nie celowac zawsze w idealny srodek
        aimOffX = (RNG.nextDouble() - 0.5) * 0.5;
        aimOffY = (RNG.nextDouble() - 0.5) * 0.5;
        aimOffZ = (RNG.nextDouble() - 0.5) * 0.5;
        selectTool(mc, p);
        targetTicks = 0;
        stuckPos = null;
        stuckChecks = 0;
        reactionDelay = RNG.nextInt(2); // 0-1 tick miedzy blokami (Efficiency 10 = prawie natychmiast)
    }

    static void tickMiner(MinecraftClient mc) {
        if (!active) return;
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null || mc.interactionManager == null) { active = false; return; }
        if (mc.currentScreen != null) { // GUI/czat otwarte - wstrzymaj
            mc.options.attackKey.setPressed(false);
            mc.options.forwardKey.setPressed(false);
            return;
        }

        // inne mody (TotemBot / AimAssist / FakeLag z Nova) - ustepujemy im, zeby sie nie gryzly
        if (player.age % 10 == 0) {
            String c = conflict();
            if (c != null) {
                if (!pausedByOther) msg("Pauza - aktywne: " + c + ". Wylacz to, a ruszę dalej.");
                pausedByOther = true;
            } else {
                if (pausedByOther) msg("Wznawiam kopanie.");
                pausedByOther = false;
            }
        }
        if (pausedByOther) {
            mc.options.attackKey.setPressed(false);
            mc.options.forwardKey.setPressed(false);
            mc.options.jumpKey.setPressed(false);
            return;
        }

        // losowe krotkie przerwy jak u czlowieka
        if (pauseTicks > 0) {
            pauseTicks--;
            mc.options.attackKey.setPressed(false);
            mc.options.forwardKey.setPressed(false);
            return;
        }
        if (RNG.nextInt(900) == 0) { pauseTicks = 4 + RNG.nextInt(14); return; }

        BlockPos[] region = regions.get(regionIndex);

        if (target == null || !minable(mc, target) || !inRegion(target, region) || blacklist.contains(target)) {
            BlockPos next = findTarget(mc, region);
            if (next == null) {
                regionIndex++;
                if (regionIndex >= regions.size()) { stop("Skonczone! Obszar wykopany."); return; }
                blacklist.clear();
                msg("Nastepny obszar...");
                return;
            }
            pickTarget(mc, next);
        }

        if (reactionDelay > 0) { reactionDelay--; mc.options.attackKey.setPressed(false); return; }

        Vec3d eye = player.getEyePos();
        double dist = eye.distanceTo(Vec3d.ofCenter(target));

        if (dist > 4.3) {
            // cel za daleko: obroc sie do niego, a po drodze KOP to, co stoi na przeszkodzie (w obszarze)
            smoothLookAt(mc, Vec3d.ofCenter(target).add(aimOffX, aimOffY, aimOffZ));

            BlockPos ahead = null;
            if (mc.crosshairTarget instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK) {
                ahead = h.getBlockPos();
            }
            Vec3d tc = Vec3d.ofCenter(target);
            double hd = Math.hypot(tc.x - eye.x, tc.z - eye.z);
            double dy = tc.y - eye.y;
            boolean mostlyVertical = Math.abs(dy) > hd;      // cel glownie nad/pod nami - chodzenie nic nie da
            boolean blocked = player.horizontalCollision || mostlyVertical;
            boolean digging = false;

            if (ahead != null && inRegion(ahead, region) && minable(mc, ahead)
                    && eye.distanceTo(Vec3d.ofCenter(ahead)) < 4.3 && (blocked || eye.distanceTo(Vec3d.ofCenter(ahead)) < 2.5)) {
                if (!ahead.equals(lastDig)) { selectTool(mc, ahead); lastDig = ahead; }
                mc.options.attackKey.setPressed(true);
                mc.options.forwardKey.setPressed(false);
                digging = true;
            } else {
                mc.options.attackKey.setPressed(false);
                mc.options.forwardKey.setPressed(!mostlyVertical);
            }
            mc.options.jumpKey.setPressed(!digging && player.horizontalCollision && player.isOnGround());

            // co ~20 tickow sprawdz, czy sie w ogole ruszamy albo kopiemy; jak nie - pomin ten cel
            if (player.age % 20 == 0) {
                Vec3d now = player.getPos();
                if (!digging && stuckPos != null && now.distanceTo(stuckPos) < 0.3) stuckChecks++;
                else stuckChecks = 0;
                stuckPos = now;
                if (stuckChecks >= 3) {
                    blacklist.add(target);
                    target = null;
                    stuckChecks = 0;
                    stuckPos = null;
                    mc.options.forwardKey.setPressed(false);
                    mc.options.jumpKey.setPressed(false);
                    mc.options.attackKey.setPressed(false);
                    return;
                }
            }
            debugInfo(mc, digging ? "kopie droge" : "idzie", dist);
            return;
        }
        mc.options.forwardKey.setPressed(false);
        mc.options.jumpKey.setPressed(false);

        // na co patrzy celownik?
        BlockPos looked = null;
        if (mc.crosshairTarget instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            looked = hit.getBlockPos();
        }

        if (looked != null && !looked.equals(target) && inRegion(looked, region) && minable(mc, looked)) {
            // cos zaslania wybrany blok - kop to zamiast tego
            target = looked;
            selectTool(mc, target);
        }

        if (looked != null && looked.equals(target)) {
            // celownik juz jest na celu: NIE kreć kamera, tylko kop
            mc.options.attackKey.setPressed(true);
            targetTicks++;
            debugInfo(mc, "kopie", dist);
        } else {
            // dopiero teraz obracamy kamere do celu
            mc.options.attackKey.setPressed(false);
            smoothLookAt(mc, aimPoint(mc, target));
            targetTicks++;
            debugInfo(mc, "celuje", dist);
        }

        // utknelismy na tym bloku (np. zaslania go cos spoza obszaru) - pomin go
        if (targetTicks > 100) {
            blacklist.add(target);
            target = null;
            targetTicks = 0;
            mc.options.attackKey.setPressed(false);
        }
    }

    /** Punkt celowania: srodek sciany bloku zwroconej do gracza (+ drobny losowy szum). */
    static Vec3d aimPoint(MinecraftClient mc, BlockPos t) {
        Vec3d c = Vec3d.ofCenter(t);
        Vec3d toEye = mc.player.getEyePos().subtract(c);
        double ax = Math.abs(toEye.x), ay = Math.abs(toEye.y), az = Math.abs(toEye.z);
        double nx = aimOffX * 0.4, ny = aimOffY * 0.4, nz = aimOffZ * 0.4;
        if (ay >= ax && ay >= az) return c.add(nx, Math.signum(toEye.y) * 0.4, nz);
        if (ax >= az) return c.add(Math.signum(toEye.x) * 0.4, ny, nz);
        return c.add(nx, ny, Math.signum(toEye.z) * 0.4);
    }

    static void debugInfo(MinecraftClient mc, String state, double dist) {
        if (!debug || mc.player.age % 10 != 0) return;
        String cross = (mc.crosshairTarget instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK)
                ? h.getBlockPos().toShortString() : "-";
        mc.player.sendMessage(Text.literal("[MineBot] " + state + " cel=" + target.toShortString()
                + " d=" + String.format("%.1f", dist) + " celownik=" + cross
                + " proby=" + targetTicks + " czarna=" + blacklist.size()), true);
    }

    // ------------------------------------------------------------------ zgodnosc z innymi modami

    /** Zwraca nazwe kolidujacego moda albo null. Wszystko przez refleksje - bez twardych zaleznosci. */
    static String conflict() {
        // TotemBot: koliduje gdy nagrywa / czeka / odtwarza trase
        try {
            if (FabricLoader.getInstance().isModLoaded("totembot")) {
                for (net.fabricmc.api.ClientModInitializer e : FabricLoader.getInstance()
                        .getEntrypoints("client", net.fabricmc.api.ClientModInitializer.class)) {
                    if (e.getClass().getName().equals("com.example.totembot.TotemBot")) {
                        Field f = e.getClass().getDeclaredField("state");
                        f.setAccessible(true);
                        Object v = f.get(e);
                        if (v != null && !v.toString().equals("IDLE")) return "TotemBot (" + v + ")";
                    }
                }
            }
        } catch (Throwable ignored) { }

        // Nova Client: AimAssist steruje obrotem glowy, FakeLag trzyma pakiety - oba psuja kopanie
        try {
            if (FabricLoader.getInstance().isModLoaded("novaclient")) {
                Class<?> mm = Class.forName("com.nova.client.module.ModuleManager", true,
                        MineBotMod.class.getClassLoader());
                Field f = mm.getDeclaredField("MODULES");
                f.setAccessible(true);
                for (Object m : (List<?>) f.get(null)) {
                    String n = m.getClass().getSimpleName();
                    if (n.equals("AimAssist") || n.equals("FakeLag")) {
                        Method is = findMethod(m.getClass(), "isEnabled");
                        if (is != null && Boolean.TRUE.equals(is.invoke(m))) return "Nova " + n;
                    }
                }
            }
        } catch (Throwable ignored) { }
        return null;
    }

    static Method findMethod(Class<?> c, String name) {
        for (; c != null; c = c.getSuperclass()) {
            try {
                Method m = c.getDeclaredMethod(name);
                m.setAccessible(true);
                return m;
            } catch (NoSuchMethodException ignored) { }
        }
        return null;
    }

    // ------------------------------------------------------------------ plynny celownik

    static void smoothLookAt(MinecraftClient mc, Vec3d point) {
        ClientPlayerEntity p = mc.player;
        Vec3d eye = p.getEyePos();
        double dx = point.x - eye.x, dy = point.y - eye.y, dz = point.z - eye.z;
        float targetYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90f;
        float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));

        float dYaw = MathHelper.wrapDegrees(targetYaw - p.getYaw());
        if (Math.hypot(dx, dz) < 0.7) dYaw = 0f; // cel pod/nad nogami - yaw jest wtedy niestabilny, nie kreć
        float dPitch = targetPitch - p.getPitch();

        // latwosc: ~25% roznicy na tick + szum, z limitem predkosci
        float stepYaw = clamp(dYaw * (0.40f + RNG.nextFloat() * 0.20f), 30f) + noise();
        float stepPitch = clamp(dPitch * (0.40f + RNG.nextFloat() * 0.20f), 22f) + noise() * 0.6f;
        if (Math.abs(dYaw) < 0.4f) stepYaw = 0;
        if (Math.abs(dPitch) < 0.4f) stepPitch = 0;

        // dopasowanie do kroku myszy (GCD) jak przy prawdziwej myszce
        double sens = mc.options.getMouseSensitivity().getValue() * 0.6 + 0.2;
        float gcd = (float) (sens * sens * sens * 8.0 * 0.15);
        stepYaw = Math.round(stepYaw / gcd) * gcd;
        stepPitch = Math.round(stepPitch / gcd) * gcd;

        p.setYaw(p.getYaw() + stepYaw);
        p.setPitch(MathHelper.clamp(p.getPitch() + stepPitch, -90f, 90f));
    }

    static float noise() { return (RNG.nextFloat() - 0.5f) * 0.5f; }
    static float clamp(float v, float max) { return MathHelper.clamp(v, -max, max); }

    // ------------------------------------------------------------------ GUI (klawisz Z)

    static class MineScreen extends Screen {
        MineScreen() { super(Text.literal("MineBot")); }

        @Override
        protected void init() {
            int cx = width / 2, y = height / 2 - 70;
            for (int i = 0; i < 4; i++) {
                final int idx = i;
                addDrawableChild(ButtonWidget.builder(Text.literal("Ustaw Pos" + (i + 1)), b -> {
                    // blok, na ktory patrzyles przed otwarciem GUI
                    setPos(idx, guiLook);
                }).dimensions(cx - 100, y + i * 24, 200, 20).build());
            }
            addDrawableChild(ButtonWidget.builder(Text.literal("START"), b -> { start(); close(); })
                    .dimensions(cx - 100, y + 108, 98, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("STOP"), b -> stop("Zatrzymano."))
                    .dimensions(cx + 2, y + 108, 98, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Wyczysc"), b -> {
                for (int i = 0; i < 4; i++) POS[i] = null;
            }).dimensions(cx - 100, y + 132, 200, 20).build());
        }

        @Override
        public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
            super.render(ctx, mouseX, mouseY, delta);
            int cx = width / 2, y = height / 2 - 90;
            ctx.drawCenteredTextWithShadow(textRenderer, "MineBot - zaznacz obszar", cx, y, 0xFFFFFF);
            String look = guiLook == null ? "brak (patrz na blok i otworz GUI)"
                    : guiLook.getX() + ", " + guiLook.getY() + ", " + guiLook.getZ();
            ctx.drawCenteredTextWithShadow(textRenderer, "Patrzysz na: " + look, cx, y + 12, 0x88FF88);
            for (int i = 0; i < 4; i++) {
                String s = POS[i] == null ? "-" : POS[i].getX() + ", " + POS[i].getY() + ", " + POS[i].getZ();
                ctx.drawTextWithShadow(textRenderer, "P" + (i + 1) + ": " + s, cx + 108, height / 2 - 64 + i * 24, 0xAAAAAA);
            }
        }
    }
}
