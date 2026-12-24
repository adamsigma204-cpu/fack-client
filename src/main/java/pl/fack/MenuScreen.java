package pl.fack;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.*;

public class MenuScreen extends Screen {
    private static final String[] TABS = {"Wszystkie", "HUD", "PvP", "Świat", "Visual", "Inne", "Wygląd"};
    private static String tab = "Wszystkie";
    private Module selected;
    private int scroll;
    private final long opened = System.currentTimeMillis();
    private final List<Hit> hits = new ArrayList<>();
    private record Hit(int x, int y, int w, int h, int button, Runnable action) {}

    public MenuScreen() { super(Text.literal("Fack Client")); }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        applyBlur();
        c.fill(0, 0, width, height, 0x40000818);
    }

    private void button(DrawContext c, int x, int y, int w, int h, String label, boolean active, int mx, int my, Runnable r) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        int tint = active ? FackClient.color(FackClient.accent) & 0xFFFFFF : 0xFFFFFF;
        Glass.panel(c, x, y, w, h, FackClient.radius, tint, active ? 100 : hover ? 60 : 28);
        c.drawCenteredTextWithShadow(textRenderer, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        hits.add(new Hit(x, y, w, h, 0, r));
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        renderBackground(c, mx, my, delta);
        hits.clear();
        int w = Math.min(440, width - 12), h = Math.min(260, height - 12);
        float t = Math.min(1f, (System.currentTimeMillis() - opened) / 220f);
        int x = (width - w) / 2, y = (height - h) / 2 + (int) ((1 - t) * (1 - t) * 30);

        Glass.panel(c, x, y, w, h, FackClient.radius * 2, 0x8FA8C8, FackClient.opacity);
        c.drawTextWithShadow(textRenderer, "✦ Fack Client", x + 14, y + 12, FackClient.color(FackClient.accent));
        button(c, x + w - 94, y + 7, 82, 18, "Edytuj HUD", false, mx, my, () -> client.setScreen(new HudEditor()));

        int ty = y + 32;
        for (String name : TABS) {
            button(c, x + 8, ty, 70, 18, name, name.equals(tab), mx, my, () -> { tab = name; selected = null; scroll = 0; });
            ty += 21;
        }

        int left = x + 86, areaW = w - 94;
        if (tab.equals("Wygląd")) {
            int bx = left, bw = areaW;
            button(c, bx, y + 34, bw, 22, "Krycie szkła: " + FackClient.opacity, false, mx, my,
                    () -> FackClient.opacity = FackClient.opacity >= 150 ? 30 : FackClient.opacity + 20);
            button(c, bx, y + 60, bw, 22, "Zaokrąglenie: " + FackClient.radius, false, mx, my,
                    () -> FackClient.radius = (FackClient.radius + 2) % 12);
            button(c, bx, y + 86, bw, 22, "Kolor akcentu: " + FackClient.COLOR_NAMES[FackClient.accent], false, mx, my,
                    () -> FackClient.accent = (FackClient.accent + 1) % FackClient.COLORS.length);
            button(c, bx, y + 112, bw, 22, "Siła zoomu: " + (int) FackClient.zoomLevel + "x", false, mx, my,
                    () -> FackClient.zoomLevel = FackClient.zoomLevel >= 8 ? 2 : FackClient.zoomLevel + 1);
        } else if (selected != null) {
            Module m = selected;
            c.drawTextWithShadow(textRenderer, m.name, left, y + 34, 0xFFFFFFFF);
            String[] labels = {
                    m.enabled ? "Włączony" : "Wyłączony",
                    "Tło: " + (m.background ? "tak" : "nie"),
                    "Cień tekstu: " + (m.shadow ? "tak" : "nie"),
                    "Kolor: " + FackClient.COLOR_NAMES[m.color],
                    String.format("Rozmiar: %.2fx", m.scale),
                    "Wróć"};
            Runnable[] actions = {
                    () -> m.enabled = !m.enabled,
                    () -> m.background = !m.background,
                    () -> m.shadow = !m.shadow,
                    () -> m.color = (m.color + 1) % FackClient.COLORS.length,
                    () -> m.scale = m.scale >= 2f ? 0.5f : m.scale + 0.25f,
                    () -> selected = null};
            for (int i = 0; i < labels.length; i++)
                button(c, left, y + 48 + i * 25, areaW, 22, labels[i], i == 0 && m.enabled, mx, my, actions[i]);
        } else {
            int cw = (areaW - 12) / 3, ch = 46, i = 0;
            c.enableScissor(left, y + 32, left + areaW + 4, y + h - 16);
            for (Module m : FackClient.MODULES) {
                if (!tab.equals("Wszystkie") && !tab.equals(m.category)) continue;
                int cx = left + (i % 3) * (cw + 6), cy = y + 32 + (i / 3) * (ch + 6) - scroll;
                i++;
                if (cy + ch < y + 32 || cy > y + h - 16) continue;
                button(c, cx, cy, cw, ch, "", m.enabled, mx, my, () -> m.enabled = !m.enabled);
                hits.add(new Hit(cx, cy, cw, ch, 1, () -> selected = m));
                c.drawCenteredTextWithShadow(textRenderer, textRenderer.trimToWidth(m.name, cw - 6), cx + cw / 2, cy + 10, 0xFFFFFFFF);
                c.drawCenteredTextWithShadow(textRenderer, m.enabled ? "● ON" : "○ OFF", cx + cw / 2, cy + 28, m.enabled ? 0xFF8CFFB0 : 0xFFAAAAAA);
            }
            c.disableScissor();
            scroll = Math.min(scroll, Math.max(0, (i + 2) / 3 * (ch + 6) - (h - 54)));
        }
        c.drawTextWithShadow(textRenderer, "LPM: włącz  PPM: opcje", left, y + h - 12, 0xFFBBBBBB);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int top = (height - Math.min(260, height - 12)) / 2;
        int bottom = height - top;
        for (Hit hit : List.copyOf(hits)) {
            if (hit.button == button && mx >= hit.x && mx < hit.x + hit.w && my >= hit.y && my < hit.y + hit.h
                    && my < bottom - 14) {
                hit.action.run();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        scroll = Math.max(0, scroll - (int) (v * 20));
        return true;
    }

    @Override
    public void removed() { FackClient.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
