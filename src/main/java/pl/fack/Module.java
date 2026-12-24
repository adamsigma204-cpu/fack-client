package pl.fack;

public class Module {
    public final String id, name, category;
    public boolean enabled, background = true, shadow = true;
    public int x, y, color = 0;
    public float scale = 1f;
    public transient int w = 60, h = 16;

    public Module(String id, String name, String category, int x, int y, boolean enabled) {
        this.id = id; this.name = name; this.category = category;
        this.x = x; this.y = y; this.enabled = enabled;
    }
}
