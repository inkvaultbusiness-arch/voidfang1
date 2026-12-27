package ink.voidfang;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.Random;

/** Screen effects: letterbox, void, speed lines, lightning, slashes, impact frames, titles. */
final class Overlay {
    static void draw(GuiGraphicsExtractor g, float partial) {
        if (!Cutscene.active()) return;
        float t = Cutscene.time(partial);
        int w = g.guiWidth(), h = g.guiHeight();
        float fade = clamp(t / 10f) * clamp((Ultimate.LENGTH - t) / 15f);

        // Void tint and vignette
        float dark = t < 122 ? 0.25f : t < 150 ? 0.7f : 0.15f;
        g.fill(0, 0, w, h, argb(dark * fade, 0x14002E));
        g.fillGradient(0, 0, w, h / 3, argb(0.8f * fade, 0x05000C), argb(0, 0x05000C));
        g.fillGradient(0, h * 2 / 3, w, h, argb(0, 0x05000C), argb(0.8f * fade, 0x05000C));

        // Falling stars
        Random stars = new Random(7);
        for (int i = 0; i < 90; i++) {
            int x = stars.nextInt(w);
            int y = (int) ((stars.nextInt(h) + t * (1 + stars.nextInt(4))) % h);
            g.fill(x, y, x + 1, y + 1 + stars.nextInt(2), argb(fade * 0.8f, i % 3 == 0 ? 0x8FEFFF : 0xFFFFFF));
        }

        // Black hole that swells while charging
        if (t < 70) {
            float r = h * (0.03f + 0.1f * t / 70f);
            for (int ring = 0; ring < 70; ring++) {
                float a = ring * 0.09f + t * 0.25f;
                ray(g, w * 0.78f, h * 0.32f, a, r * 1.05f, r * (1.3f + (ring % 5) * 0.18f), 2, argb(0.5f * fade, ring % 2 == 0 ? 0x9B3CFF : 0x63E8FF));
            }
            disc(g, w * 0.78f, h * 0.32f, r * 1.12f, argb(fade, 0xC9A0FF));
            disc(g, w * 0.78f, h * 0.32f, r, argb(fade, 0x000000));
        }

        // Anime speed lines, re-rolled every tick
        if ((t >= 40 && t < 122) || (t >= 154 && t < 170)) {
            Random r = new Random((long) t);
            float reach = (float) Math.hypot(w, h) / 2;
            for (int i = 0; i < 70; i++) {
                ray(g, w / 2f, h / 2f, r.nextFloat() * 6.283f, reach * (0.45f + r.nextFloat() * 0.3f), reach * 1.1f,
                        1 + r.nextInt(3), argb(0.55f * fade, i % 4 == 0 ? 0x63E8FF : 0xFFFFFF));
            }
        }

        // Jagged screen lightning
        if (t >= 30 && t < 122 && ((int) t / 3) % 3 == 0) {
            Random r = new Random((int) t / 3);
            for (int b = 0; b < 3; b++) {
                float x = r.nextInt(w), y = 0;
                while (y < h * 0.7f) {
                    float nx = x + r.nextInt(41) - 20, ny = y + 8 + r.nextInt(18);
                    segment(g, x, y, nx, ny, 5, argb(0.35f, 0x9B3CFF));
                    segment(g, x, y, nx, ny, 1, argb(0.95f, 0xE8FBFF));
                    x = nx; y = ny;
                }
            }
        }

        // Giant slashes that stay on screen, then shatter at detonation
        if (t >= 76 && t < 158) {
            Random r = new Random(99);
            for (int i = 0; i < 7; i++) {
                float born = 76 + i * 8, angle = r.nextFloat() * 3.1416f;
                float x = w * (0.3f + r.nextFloat() * 0.4f), y = h * (0.3f + r.nextFloat() * 0.4f);
                if (t < born) continue;
                float grow = clamp((t - born) / 3f), alpha = t < 150 ? 1f : clamp((158 - t) / 8f);
                float len = w * 0.75f * grow, spread = t > 150 ? (t - 150) * 6 : 0;
                y += (i % 2 == 0 ? spread : -spread);
                for (int side = -1; side <= 1; side += 2) {
                    ray(g, x, y, angle + (side < 0 ? 3.1416f : 0), 0, len, 7, argb(0.35f * alpha, 0x9B3CFF));
                    ray(g, x, y, angle + (side < 0 ? 3.1416f : 0), 0, len, 2, argb(alpha, 0xFFFFFF));
                }
            }
        }

        // One impact frame (white, then black) and a slow afterglow. Kept short on purpose: no rapid strobing.
        if (t >= 150 && t < 152) g.fill(0, 0, w, h, 0xF0FFFFFF);
        else if (t >= 152 && t < 154) g.fill(0, 0, w, h, 0xE0000000);
        else if (t >= 154 && t < 170) g.fill(0, 0, w, h, argb((170 - t) / 40f, 0xC9A0FF));

        // Letterbox slides in and out
        int bar = (int) (h * 0.13f * fade);
        g.fill(0, 0, w, bar, 0xFF000000);
        g.fill(0, h - bar, w, h, 0xFF000000);

        if (t >= 12 && t < 40) title(g, "THE VOID AWAKENS", h * 0.74f, 2f, clamp((t - 12) / 6f) * clamp((40 - t) / 6f), t);
        if (t >= 126 && t < 149) title(g, "VOID SEVERANCE", h * 0.5f, 4f - 1.2f * clamp((t - 126) / 5f), clamp((t - 126) / 4f), t);
    }

    private static void title(GuiGraphicsExtractor g, String text, float y, float scale, float alpha, float t) {
        if (alpha < 0.05f) return;
        g.pose().pushMatrix();
        g.pose().translate(g.guiWidth() / 2f, y);
        g.pose().scale(scale, scale);
        int jitter = ((int) t) % 2;
        var font = Minecraft.getInstance().font;
        g.centeredText(font, Component.literal(text), jitter + 1, -4, argb(alpha * 0.8f, 0x9B3CFF));
        g.centeredText(font, Component.literal(text), -jitter - 1, -4, argb(alpha * 0.8f, 0x63E8FF));
        g.centeredText(font, Component.literal(text), 0, -4, argb(alpha, 0xFFFFFF));
        g.pose().popMatrix();
    }

    private static void ray(GuiGraphicsExtractor g, float cx, float cy, float angle, float from, float to, int thick, int color) {
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().rotate(angle);
        g.fill((int) from, -thick / 2, (int) to, -thick / 2 + thick, color);
        g.pose().popMatrix();
    }

    private static void segment(GuiGraphicsExtractor g, float x1, float y1, float x2, float y2, int thick, int color) {
        ray(g, x1, y1, (float) Math.atan2(y2 - y1, x2 - x1), 0, (float) Math.hypot(x2 - x1, y2 - y1) + 1, thick, color);
    }

    private static void disc(GuiGraphicsExtractor g, float cx, float cy, float r, int color) {
        for (int y = (int) -r; y <= r; y++) {
            int half = (int) Math.sqrt(r * r - y * y);
            g.fill((int) cx - half, (int) cy + y, (int) cx + half, (int) cy + y + 1, color);
        }
    }

    private static float clamp(float v) { return Math.max(0f, Math.min(1f, v)); }

    private static int argb(float alpha, int rgb) { return ((int) (clamp(alpha) * 255) << 24) | rgb; }
}
