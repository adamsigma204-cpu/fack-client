package pl.fack;

import net.minecraft.client.gui.DrawContext;

/** Szklane panele: przezroczystość, gradient, połysk i jasna krawędź. */
public class Glass {
    private static int inset(int row, int h, int r) {
        int d = row < r ? r - row : row >= h - r ? r - (h - 1 - row) : 0;
        return d == 0 ? 0 : r - (int) Math.sqrt(r * r - d * d);
    }

    public static int alpha(int rgb, int a) {
        return (Math.max(0, Math.min(255, a)) << 24) | (rgb & 0xFFFFFF);
    }

    public static void round(DrawContext c, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int i = 0; i < h; i++) {
            int in = inset(i, h, r);
            c.fill(x + in, y + i, x + w - in, y + i + 1, color);
        }
    }

    public static void panel(DrawContext c, int x, int y, int w, int h, int r, int tint, int a) {
        r = Math.min(r, Math.min(w, h) / 2);
        round(c, x + 1, y + 3, w, h, r, 0x30000000); // cień
        for (int i = 0; i < h; i++) {
            int in = inset(i, h, r);
            float t = i / (float) h;
            c.fill(x + in, y + i, x + w - in, y + i + 1, alpha(tint, (int) (a * (1.25f - t * 0.5f))));
            int edge = alpha(0xFFFFFF, (int) (150 - 110 * t));
            c.fill(x + in, y + i, x + in + 1, y + i + 1, edge);
            c.fill(x + w - in - 1, y + i, x + w - in, y + i + 1, edge);
        }
        c.fill(x + r, y, x + w - r, y + 1, 0xB0FFFFFF);
        c.fill(x + r, y + 1, x + w - r, y + 2, 0x35FFFFFF);
        c.fill(x + r, y + h - 1, x + w - r, y + h, 0x50FFFFFF);
    }
}
