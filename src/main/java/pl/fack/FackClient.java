package pl.fack;

import com.google.gson.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import org.lwjgl.glfw.GLFW;

import java.nio.file.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class FackClient implements ClientModInitializer {
    public static final List<Module> MODULES = new ArrayList<>();
    public static final int[] COLORS = {0xFFFFFF, 0x6EC1FF, 0xB58CFF, 0xFF7EB6, 0x6DFFB0, 0xFFD166, 0xFF6B6B, -1};
    public static final String[] COLOR_NAMES = {"Biały", "Niebieski", "Fiolet", "Róż", "Mięta", "Złoty", "Czerwony", "RGB"};
    public static int opacity = 70, radius = 6, accent = 1;
    public static float zoomLevel = 4f;
    private static float zoom = 1f;
    private static KeyBinding menuKey, zoomKey;
    private static final long START = System.currentTimeMillis();
    private static final Deque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();
    private static boolean wasL, wasR;
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("fackclient.json");

    @Override
    public void onInitializeClient() {
        add("watermark", "Znak wodny", "HUD", 4, 4, true);
        add("fps", "FPS", "HUD", 4, 24, true);
        add("ping", "Ping", "HUD", 4, 44, true);
        add("cps", "CPS", "PvP", 4, 64, true);
        add("keys", "Klawisze", "PvP", 4, 84, true);
        add("armor", "Zbroja", "PvP", 4, 154, true);
        add("item", "Trzymany item", "PvP", 4, 176, false);
        add("potions", "Efekty", "PvP", 4, 196, false);
        add("coords", "Koordynaty", "Świat", 120, 4, true);
        add("direction", "Kierunek", "Świat", 120, 24, false);
        add("biome", "Biom", "Świat", 120, 44, false);
        add("day", "Dzień świata", "Świat", 120, 64, false);
        add("light", "Poziom światła", "Świat", 120, 84, false);
        add("speed", "Prędkość", "Świat", 120, 104, false);
        add("clock", "Zegar", "Inne", 240, 4, true);
        add("date", "Data", "Inne", 240, 24, false);
        add("session", "Czas gry", "Inne", 240, 44, false);
        add("memory", "Pamięć RAM", "Inne", 240, 64, false);
        add("server", "Serwer", "Inne", 240, 84, false);
        add("crosshair", "Celownik", "Visual", 0, 0, false);
        add("zoom", "Zoom (C)", "Visual", 0, 0, true);
        load();

        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("Menu Fack Client",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "Fack Client"));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("Zoom",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "Fack Client"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menuKey.wasPressed()) mc.setScreen(new MenuScreen());
        });
        HudRenderCallback.EVENT.register((ctx, tick) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            countClicks(mc);
            if (mc.player == null || mc.options.hudHidden || mc.currentScreen instanceof HudEditor) return;
            for (Module m : MODULES) if (m.enabled) draw(ctx, m);
        });
    }

    private static void add(String id, String name, String cat, int x, int y, boolean on) {
        MODULES.add(new Module(id, name, cat, x, y, on));
    }

    private static Module get(String id) {
        return MODULES.stream().filter(m -> m.id.equals(id)).findFirst().orElse(null);
    }

    public static float zoomFactor() {
        float target = zoomKey != null && zoomKey.isPressed() && get("zoom").enabled ? 1f / zoomLevel : 1f;
        zoom += (target - zoom) * 0.15f;
        return zoom;
    }

    public static int color(int index) {
        if (COLORS[index] >= 0) return 0xFF000000 | COLORS[index];
        float hue = (System.currentTimeMillis() % 4000) / 4000f;
        return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.6f, 1f);
    }

    private static void countClicks(MinecraftClient mc) {
        long win = mc.getWindow().getHandle(), now = System.currentTimeMillis();
        boolean l = GLFW.glfwGetMouseButton(win, 0) == 1, r = GLFW.glfwGetMouseButton(win, 1) == 1;
        if (l && !wasL && mc.currentScreen == null) LEFT.add(now);
        if (r && !wasR && mc.currentScreen == null) RIGHT.add(now);
        wasL = l; wasR = r;
        while (!LEFT.isEmpty() && now - LEFT.peek() > 1000) LEFT.poll();
        while (!RIGHT.isEmpty() && now - RIGHT.peek() > 1000) RIGHT.poll();
    }

    private static List<String> lines(Module m) {
        MinecraftClient mc = MinecraftClient.getInstance();
        var p = mc.player;
        BlockPos pos = p.getBlockPos();
        switch (m.id) {
            case "watermark": return List.of("✦ Fack Client");
            case "fps": return List.of(mc.getCurrentFps() + " FPS");
            case "ping": {
                var e = mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
                return List.of((e == null ? 0 : e.getLatency()) + " ms");
            }
            case "cps": return List.of("CPS " + LEFT.size() + " | " + RIGHT.size());
            case "coords": return List.of("XYZ " + pos.getX() + " " + pos.getY() + " " + pos.getZ());
            case "direction": return List.of("Kierunek: " + p.getHorizontalFacing().asString());
            case "biome": return List.of(mc.world.getBiome(pos).getKey().map(k -> k.getValue().getPath()).orElse("?"));
            case "day": return List.of("Dzień " + mc.world.getTimeOfDay() / 24000L);
            case "light": return List.of("Światło " + mc.world.getLightLevel(pos));
            case "speed": return List.of(String.format("%.1f b/s", Math.hypot(p.getX() - p.prevX, p.getZ() - p.prevZ) * 20));
            case "clock": return List.of(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
            case "date": return List.of(LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
            case "session": {
                long s = (System.currentTimeMillis() - START) / 1000;
                return List.of(String.format("Sesja %d:%02d:%02d", s / 3600, s / 60 % 60, s % 60));
            }
            case "memory": {
                Runtime r = Runtime.getRuntime();
                return List.of("RAM " + (r.totalMemory() - r.freeMemory()) / 1048576 + " MB");
            }
            case "server": return List.of(mc.getCurrentServerEntry() == null ? "Singleplayer" : mc.getCurrentServerEntry().address);
            case "item": {
                ItemStack s = p.getMainHandStack();
                if (s.isEmpty()) return List.of("Pusta ręka");
                String d = s.isDamageable() ? " [" + (s.getMaxDamage() - s.getDamage()) + "]" : " x" + s.getCount();
                return List.of(s.getName().getString() + d);
            }
            case "potions": {
                List<String> out = new ArrayList<>();
                for (StatusEffectInstance e : p.getStatusEffects()) {
                    int s = e.getDuration() / 20;
                    out.add(e.getEffectType().value().getName().getString() + " " + (e.getAmplifier() + 1)
                            + (e.isInfinite() ? "" : String.format("  %d:%02d", s / 60, s % 60)));
                }
                return out.isEmpty() ? List.of("Brak efektów") : out;
            }
            default: return List.of(m.name);
        }
    }

    public static void draw(DrawContext c, Module m) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int col = color(m.color);
        if (m.id.equals("zoom")) return;
        if (m.id.equals("crosshair")) {
            int cx = c.getScaledWindowWidth() / 2, cy = c.getScaledWindowHeight() / 2;
            int s = Math.round(4 * m.scale);
            c.fill(cx - s - 2, cy, cx - 2, cy + 1, col);
            c.fill(cx + 3, cy, cx + s + 3, cy + 1, col);
            c.fill(cx, cy - s - 2, cx + 1, cy - 2, col);
            c.fill(cx, cy + 3, cx + 1, cy + s + 3, col);
            return;
        }
        c.getMatrices().push();
        c.getMatrices().translate(m.x, m.y, 0);
        c.getMatrices().scale(m.scale, m.scale, 1);
        if (m.id.equals("keys")) {
            m.w = 68; m.h = 66;
            var o = mc.options;
            key(c, m, "W", 23, 0, 22, o.forwardKey.isPressed());
            key(c, m, "A", 0, 23, 22, o.leftKey.isPressed());
            key(c, m, "S", 23, 23, 22, o.backKey.isPressed());
            key(c, m, "D", 46, 23, 22, o.rightKey.isPressed());
            key(c, m, "SPACJA", 0, 46, 68, o.jumpKey.isPressed());
        } else if (m.id.equals("armor")) {
            m.w = 80; m.h = 20;
            if (m.background) Glass.panel(c, 0, 0, m.w, m.h, radius, 0x202838, opacity);
            int i = 0;
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack s = mc.player.getEquippedStack(slot);
                c.drawItem(s, 2 + i * 20, 2);
                c.drawStackOverlay(mc.textRenderer, s, 2 + i++ * 20, 2);
            }
        } else {
            List<String> text = lines(m);
            m.w = text.stream().mapToInt(mc.textRenderer::getWidth).max().orElse(40) + 12;
            m.h = text.size() * 11 + 6;
            if (m.background) Glass.panel(c, 0, 0, m.w, m.h, radius, 0x202838, opacity);
            for (int i = 0; i < text.size(); i++)
                c.drawText(mc.textRenderer, text.get(i), 6, 5 + i * 11, col, m.shadow);
        }
        c.getMatrices().pop();
    }

    private static void key(DrawContext c, Module m, String label, int x, int y, int w, boolean down) {
        var tr = MinecraftClient.getInstance().textRenderer;
        int h = w > 22 ? 18 : 22;
        if (m.background || down) Glass.panel(c, x, y, w, h, radius, down ? 0xFFFFFF : 0x202838, down ? 150 : opacity);
        c.drawText(tr, label, x + (w - tr.getWidth(label)) / 2, y + (h - 8) / 2, color(m.color), m.shadow);
    }

    public static void save() {
        JsonObject root = new JsonObject();
        root.addProperty("opacity", opacity);
        root.addProperty("radius", radius);
        root.addProperty("accent", accent);
        root.addProperty("zoom", zoomLevel);
        for (Module m : MODULES) root.add(m.id, new Gson().toJsonTree(m));
        try { Files.writeString(FILE, root.toString()); } catch (Exception e) { e.printStackTrace(); }
    }

    private static void load() {
        if (!Files.exists(FILE)) return;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            opacity = root.get("opacity").getAsInt();
            radius = root.get("radius").getAsInt();
            accent = root.get("accent").getAsInt();
            zoomLevel = root.get("zoom").getAsFloat();
            for (Module m : MODULES) {
                JsonObject o = root.getAsJsonObject(m.id);
                if (o == null) continue;
                m.enabled = o.get("enabled").getAsBoolean();
                m.background = o.get("background").getAsBoolean();
                m.shadow = o.get("shadow").getAsBoolean();
                m.x = o.get("x").getAsInt();
                m.y = o.get("y").getAsInt();
                m.color = o.get("color").getAsInt();
                m.scale = o.get("scale").getAsFloat();
            }
        } catch (Exception e) { e.printStackTrace(); }
    }
}
