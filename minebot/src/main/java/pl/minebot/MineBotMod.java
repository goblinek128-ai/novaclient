package pl.minebot;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * MineBot - zaznacz obszar (.mine pos1 / pos2, opcjonalnie pos3 / pos4), a bot go wykopie.
 * Klawisz Z otwiera GUI. Komendy na czacie: .mine pos1..pos4, .mine start, .mine stop, .mine clear, .mine debug
 *
 * Jak to dziala (krotko):
 *  - Klawisz ataku jest trzymany caly czas, kiedy celownik jest na bloku z obszaru. Dzieki temu vanilla
 *    lamie kolejny blok w tym samym ticku, w ktorym celownik na niego najedzie (przy Efficiency 10 blok pada od razu).
 *  - Kamera plynnie "zamiata" obszar: zawsze celuje w odsloniety blok o najmniejszym kacie od aktualnego celownika.
 *  - Jak w zasiegu nic nie zostalo, bot idzie do najblizszego bloku i kopie to, co stoi mu na drodze.
 */
public class MineBotMod implements ClientModInitializer {

    static final BlockPos[] POS = new BlockPos[4];
    static final Random RNG = new Random();
    static KeyBinding openGui;

    // --- stan ---
    static boolean active = false;
    static boolean debug = false;
    static final List<BlockPos[]> regions = new ArrayList<>(); // [min, max]
    static int regionIndex = 0;
    static BlockPos target = null;       // blok w zasiegu, ktory aktualnie "zamiatamy"
    static BlockPos farTarget = null;    // gdy w zasiegu nic nie ma: dokad idziemy
    static final Set<BlockPos> blacklist = new HashSet<>();
    static int targetTicks = 0;
    static boolean pausedByOther = false;
    static BlockPos lastToolPos = null;
    static Vec3d stuckPos = null;
    static int stuckChecks = 0;
    static int retries = 0;
    static BlockPos guiLook = null;
    static double aimOffX, aimOffY, aimOffZ;

    static final double REACH_PICK = 4.2;   // do tej odleglosci wybieramy bloki
    static final double REACH_KEEP = 4.7;   // powyzej tego porzucamy cel (gracz sie oddalil)
    static final double REACH_WALK = 4.4;   // powyzej tego bot idzie, zamiast kopac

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

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            active = false;
            target = null;
            farTarget = null;
            release(client);
        });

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
            default -> msg("Uzycie: .mine pos1 | pos2 | pos3 | pos4 | start | stop | clear | debug");
        }
    }

    /** Blok, na ktory patrzysz (zasieg 64 bloki). */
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
        if (i == 1 && POS[0] != null) start(); // auto-start po pos1+pos2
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
        retries = 0;
        resetTargets();
        blacklist.clear();
        active = true;
        msg("Start! Obszarow do wykopania: " + regions.size());
    }

    static void stop(String why) {
        active = false;
        resetTargets();
        release(MinecraftClient.getInstance());
        msg(why);
    }

    static void resetTargets() {
        target = null;
        farTarget = null;
        targetTicks = 0;
        stuckPos = null;
        stuckChecks = 0;
        lastToolPos = null;
    }

    static void release(MinecraftClient mc) {
        if (mc == null || mc.options == null) return;
        mc.options.attackKey.setPressed(false);
        mc.options.forwardKey.setPressed(false);
        mc.options.jumpKey.setPressed(false);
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

    // ------------------------------------------------------------------ glowna petla

    static void tickMiner(MinecraftClient mc) {
        if (!active) return;
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null || mc.interactionManager == null) { active = false; return; }

        if (mc.currentScreen != null) { release(mc); return; } // GUI / czat otwarte - wstrzymaj

        // inne mody (TotemBot / AimAssist / FakeLag z Nova) - ustepujemy, zeby sie nie gryzly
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
        if (pausedByOther) { release(mc); return; }

        BlockPos[] region = regions.get(regionIndex);
        Vec3d eye = player.getEyePos();

        // 1) czy aktualny cel nadal jest dobry?
        if (target != null && (!minable(mc, target) || !inRegion(target, region)
                || blacklist.contains(target) || eye.distanceTo(Vec3d.ofCenter(target)) > REACH_KEEP)) {
            target = null;
        }

        // 2) wybierz nowy cel w zasiegu (odsloniety, najmniejszy kat od celownika)
        if (target == null) {
            target = findInReach(mc, region);
            if (target != null) {
                targetTicks = 0;
                farTarget = null;
                aimOffX = (RNG.nextDouble() - 0.5) * 0.5;
                aimOffY = (RNG.nextDouble() - 0.5) * 0.5;
                aimOffZ = (RNG.nextDouble() - 0.5) * 0.5;
            }
        }

        if (target != null) {
            mineInReach(mc, region);
            return;
        }

        // 3) nic w zasiegu - idz do najblizszego bloku
        if (farTarget != null && (!minable(mc, farTarget) || !inRegion(farTarget, region) || blacklist.contains(farTarget))) {
            farTarget = null;
        }
        if (farTarget == null) {
            farTarget = findNearest(mc, region);
            stuckPos = null;
            stuckChecks = 0;
        }
        if (farTarget == null) { // nic wiecej do kopania w tym obszarze
            if (!blacklist.isEmpty() && retries < 3) {
                // wroc do blokow, ktore wczesniej sie nie udaly - zeby nic nie zostalo
                retries++;
                blacklist.clear();
                resetTargets();
                return;
            }
            release(mc);
            retries = 0;
            regionIndex++;
            blacklist.clear();
            resetTargets();
            if (regionIndex >= regions.size()) stop("Skonczone! Obszar wykopany.");
            else msg("Nastepny obszar...");
            return;
        }
        walkTowards(mc, region);
    }

    /** Kopanie: atak trzymany, gdy celownik jest na bloku z obszaru; kamera zamiata do kolejnego celu. */
    static void mineInReach(MinecraftClient mc, BlockPos[] region) {
        ClientPlayerEntity player = mc.player;
        mc.options.forwardKey.setPressed(false);
        mc.options.jumpKey.setPressed(false);

        BlockPos looked = crosshairBlock(mc);
        boolean onRegionBlock = looked != null && inRegion(looked, region) && minable(mc, looked);

        if (onRegionBlock) {
            if (!looked.equals(lastToolPos)) { selectTool(mc, looked); lastToolPos = looked; }
            mc.options.attackKey.setPressed(true);
        } else {
            mc.options.attackKey.setPressed(false);
        }

        boolean onTarget = looked != null && looked.equals(target);
        boolean slowBlockUnderCrosshair = false;
        if (onRegionBlock && !onTarget) {
            // cos stoi na drodze do celu (albo zamiatamy po drodze) - jesli to wolny blok, dokoncz go zanim ruszysz kamera
            float d = mc.world.getBlockState(looked).calcBlockBreakingDelta(player, mc.world, looked);
            slowBlockUnderCrosshair = d < 1.0f;
        }

        if (!onTarget && !slowBlockUnderCrosshair) {
            smoothLookAt(mc, aimPoint(mc, target));
        }

        // utknelismy na jednym bloku (np. zaslania go cos spoza obszaru) - pomin go
        if (++targetTicks > 200) {
            blacklist.add(target);
            target = null;
            targetTicks = 0;
            mc.options.attackKey.setPressed(false);
        }
        debugInfo(mc, onTarget ? "kopie cel" : (onRegionBlock ? "kopie po drodze" : "celuje"), target);
    }

    /** Brak bloków w zasiegu: podejdz do najblizszego, po drodze kop przeszkody z obszaru. */
    static void walkTowards(MinecraftClient mc, BlockPos[] region) {
        ClientPlayerEntity player = mc.player;
        Vec3d eye = player.getEyePos();
        Vec3d tc = Vec3d.ofCenter(farTarget);

        // czy po ruchu cos jest juz w zasiegu? (co 3 ticki, zeby nie liczyc w kolko)
        if (player.age % 3 == 0 && findInReach(mc, region) != null) {
            farTarget = null;
            return;
        }

        smoothLookAt(mc, tc);

        double hd = Math.hypot(tc.x - eye.x, tc.z - eye.z);
        double dy = tc.y - eye.y;
        boolean mostlyVertical = Math.abs(dy) > hd;
        BlockPos ahead = crosshairBlock(mc);
        boolean digging = false;

        if (ahead != null && inRegion(ahead, region) && minable(mc, ahead)) {
            double da = eye.distanceTo(Vec3d.ofCenter(ahead));
            if (da < 4.3 && (player.horizontalCollision || mostlyVertical || da < 2.5)) {
                if (!ahead.equals(lastToolPos)) { selectTool(mc, ahead); lastToolPos = ahead; }
                mc.options.attackKey.setPressed(true);
                mc.options.forwardKey.setPressed(false);
                digging = true;
            }
        }
        if (!digging) {
            mc.options.attackKey.setPressed(false);
            mc.options.forwardKey.setPressed(!mostlyVertical);
        }
        mc.options.jumpKey.setPressed(!digging && player.horizontalCollision && player.isOnGround());

        // co sekunde: czy sie ruszamy albo kopiemy? jak nie przez ~3 s - pomin ten blok
        if (player.age % 20 == 0) {
            Vec3d now = player.getPos();
            if (!digging && stuckPos != null && now.distanceTo(stuckPos) < 0.3) stuckChecks++;
            else stuckChecks = 0;
            stuckPos = now;
            if (stuckChecks >= 3) {
                blacklist.add(farTarget);
                farTarget = null;
                stuckChecks = 0;
                stuckPos = null;
                release(mc);
            }
        }
        debugInfo(mc, digging ? "kopie droge" : "idzie", farTarget);
    }

    // ------------------------------------------------------------------ wybor blokow

    static boolean minable(MinecraftClient mc, BlockPos p) {
        BlockState s = mc.world.getBlockState(p);
        return !s.isAir() && s.getFluidState().isEmpty() && s.getHardness(mc.world, p) >= 0;
    }

    static boolean inRegion(BlockPos p, BlockPos[] r) {
        return p.getX() >= r[0].getX() && p.getX() <= r[1].getX()
                && p.getY() >= r[0].getY() && p.getY() <= r[1].getY()
                && p.getZ() >= r[0].getZ() && p.getZ() <= r[1].getZ();
    }

    static BlockPos crosshairBlock(MinecraftClient mc) {
        if (mc.crosshairTarget instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK) return h.getBlockPos();
        return null;
    }

    static boolean isExposed(MinecraftClient mc, BlockPos p) {
        for (Direction dir : Direction.values()) {
            BlockPos n = p.offset(dir);
            if (!mc.world.getBlockState(n).isSolidBlock(mc.world, n)) return true;
        }
        return false;
    }

    /** Odsloniety blok w zasiegu o najmniejszym kacie od aktualnego celownika (kamera kreci sie najmniej). */
    static BlockPos findInReach(MinecraftClient mc, BlockPos[] r) {
        ClientPlayerEntity pl = mc.player;
        Vec3d eye = pl.getEyePos();
        Vec3d look = pl.getRotationVec(1.0f);
        final int reach = 5;

        BlockPos pp = pl.getBlockPos();
        int x0 = Math.max(r[0].getX(), pp.getX() - reach), x1 = Math.min(r[1].getX(), pp.getX() + reach);
        int y0 = Math.max(r[0].getY(), pp.getY() - reach), y1 = Math.min(r[1].getY(), pp.getY() + reach + 1);
        int z0 = Math.max(r[0].getZ(), pp.getZ() - reach), z1 = Math.min(r[1].getZ(), pp.getZ() + reach);

        BlockPos bestExposed = null, bestAny = null;
        double scoreExposed = -1e9, scoreAny = -1e9;
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!minable(mc, p) || blacklist.contains(p)) continue;
                    Vec3d c = Vec3d.ofCenter(p);
                    double d = eye.distanceTo(c);
                    if (d > REACH_PICK) continue;
                    double score = c.subtract(eye).normalize().dotProduct(look) - d * 0.01;
                    if (score > scoreAny) { scoreAny = score; bestAny = p; }
                    if (score > scoreExposed && isExposed(mc, p)) { scoreExposed = score; bestExposed = p; }
                }
            }
        }
        return bestExposed != null ? bestExposed : bestAny;
    }

    /** Najblizszy blok z calego obszaru (gdy w zasiegu nic nie ma). */
    static BlockPos findNearest(MinecraftClient mc, BlockPos[] r) {
        Vec3d eye = mc.player.getEyePos();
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

    // ------------------------------------------------------------------ auto tool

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
        if (stack.isDamageable() && stack.getMaxDamage() - stack.getDamage() <= 2) return 0.0f; // zaraz sie zepsuje
        return stack.getMiningSpeedMultiplier(st);
    }

    // ------------------------------------------------------------------ zgodnosc z innymi modami

    static String conflict() {
        try {
            if (FabricLoader.getInstance().isModLoaded("totembot")) {
                for (ClientModInitializer e : FabricLoader.getInstance().getEntrypoints("client", ClientModInitializer.class)) {
                    if (e.getClass().getName().equals("com.example.totembot.TotemBot")) {
                        Field f = e.getClass().getDeclaredField("state");
                        f.setAccessible(true);
                        Object v = f.get(e);
                        if (v != null && !v.toString().equals("IDLE")) return "TotemBot (" + v + ")";
                    }
                }
            }
        } catch (Throwable ignored) { }
        try {
            if (FabricLoader.getInstance().isModLoaded("novaclient")) {
                Class<?> mm = Class.forName("com.nova.client.module.ModuleManager", true, MineBotMod.class.getClassLoader());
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

    // ------------------------------------------------------------------ celownik

    /** Srodek sciany bloku zwroconej do gracza (+ drobny losowy szum). */
    static Vec3d aimPoint(MinecraftClient mc, BlockPos t) {
        Vec3d c = Vec3d.ofCenter(t);
        Vec3d toEye = mc.player.getEyePos().subtract(c);
        double ax = Math.abs(toEye.x), ay = Math.abs(toEye.y), az = Math.abs(toEye.z);
        double nx = aimOffX * 0.4, ny = aimOffY * 0.4, nz = aimOffZ * 0.4;
        if (ay >= ax && ay >= az) return c.add(nx, Math.signum(toEye.y) * 0.4, nz);
        if (ax >= az) return c.add(Math.signum(toEye.x) * 0.4, ny, nz);
        return c.add(nx, ny, Math.signum(toEye.z) * 0.4);
    }

    static void smoothLookAt(MinecraftClient mc, Vec3d point) {
        ClientPlayerEntity p = mc.player;
        Vec3d eye = p.getEyePos();
        double dx = point.x - eye.x, dy = point.y - eye.y, dz = point.z - eye.z;
        float targetYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90f;
        float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));

        float dYaw = MathHelper.wrapDegrees(targetYaw - p.getYaw());
        float dPitch = targetPitch - p.getPitch();
        if (Math.hypot(dx, dz) < 0.7) dYaw = 0f; // cel pod/nad nogami - yaw niestabilny

        float stepYaw = clamp(dYaw * (0.45f + RNG.nextFloat() * 0.20f), 35f) + noise();
        float stepPitch = clamp(dPitch * (0.45f + RNG.nextFloat() * 0.20f), 25f) + noise() * 0.6f;
        if (Math.abs(dYaw) < 0.4f) stepYaw = 0;
        if (Math.abs(dPitch) < 0.4f) stepPitch = 0;

        // krok myszy (GCD) jak przy prawdziwej myszce
        double sens = mc.options.getMouseSensitivity().getValue() * 0.6 + 0.2;
        float gcd = (float) (sens * sens * sens * 8.0 * 0.15);
        stepYaw = Math.round(stepYaw / gcd) * gcd;
        stepPitch = Math.round(stepPitch / gcd) * gcd;

        p.setYaw(p.getYaw() + stepYaw);
        p.setPitch(MathHelper.clamp(p.getPitch() + stepPitch, -90f, 90f));
    }

    static float noise() { return (RNG.nextFloat() - 0.5f) * 0.5f; }
    static float clamp(float v, float max) { return MathHelper.clamp(v, -max, max); }

    static void debugInfo(MinecraftClient mc, String state, BlockPos t) {
        if (!debug || mc.player.age % 10 != 0) return;
        BlockPos cb = crosshairBlock(mc);
        mc.player.sendMessage(Text.literal("[MineBot] " + state
                + " cel=" + (t == null ? "-" : t.toShortString())
                + " celownik=" + (cb == null ? "-" : cb.toShortString())
                + " proby=" + targetTicks + " czarna=" + blacklist.size()), true);
    }

    // ------------------------------------------------------------------ GUI (klawisz Z)

    static class MineScreen extends Screen {
        MineScreen() { super(Text.literal("MineBot")); }

        @Override
        protected void init() {
            int cx = width / 2, y = height / 2 - 70;
            for (int i = 0; i < 4; i++) {
                final int idx = i;
                addDrawableChild(ButtonWidget.builder(Text.literal("Ustaw Pos" + (i + 1)),
                        b -> setPos(idx, guiLook)).dimensions(cx - 100, y + i * 24, 200, 20).build());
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
