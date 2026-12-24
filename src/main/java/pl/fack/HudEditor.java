package pl.fack;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class HudEditor extends Screen {
    private Module drag;
    private int dx, dy;

    public HudEditor() { super(Text.literal("Edytor HUD")); }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {}

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        if (client.player == null) return;
        c.fill(0, 0, width, height, 0x50000000);
        for (Module m : FackClient.MODULES) if (m.enabled) FackClient.draw(c, m);
        c.drawCenteredTextWithShadow(textRenderer, "Przeciągnij elementy, ESC zapisuje", width / 2, height / 2 - 20, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (Module m : FackClient.MODULES) {
            if (!m.enabled || m.id.equals("zoom") || m.id.equals("crosshair")) continue;
            if (mx >= m.x && mx <= m.x + m.w * m.scale && my >= m.y && my <= m.y + m.h * m.scale) {
                drag = m; dx = (int) mx - m.x; dy = (int) my - m.y;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double ox, double oy) {
        if (drag == null) return false;
        drag.x = Math.max(0, Math.min(width - 10, (int) mx - dx));
        drag.y = Math.max(0, Math.min(height - 10, (int) my - dy));
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) { drag = null; return true; }

    @Override
    public void removed() { FackClient.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
