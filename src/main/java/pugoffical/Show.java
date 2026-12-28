package pugoffical;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

final class Show {
    static final String[] LABEL = {"PAYMENT", "NICE!", "HUGE!", "INSANE!!", "GODLIKE!!!"};
    static final int[] COLOR = {0xA64BFF, 0x2AD4FF, 0xE08BFF, 0x6F8CFF, 0xFFD36B};
    static final Style FONT = Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("pugoffical", "bold")));

    static int tier(double a) { return a >= 1e9 ? 4 : a >= 1e8 ? 3 : a >= 1e7 ? 2 : a > 500 ? 1 : 0; }
    static long length(double a) { return new long[] {4000, 5000, 6000, 8000, 12000}[tier(a)]; }

    // Right hand parts: x1, y1, x2, y2, radius, kind (0 gold, 1 silver cuff, 2 dark sleeve). The left hand mirrors the arm.
    static final float[][] LEFT = {
        {-165, 30, -82, 10, 24, 2}, {-78, -10, -68, 28, 8, 1}, {-50, 5, -14, 0, 23, 0},
        {14, -16, 34, -4, 7, 0}, {18, -4, 38, 8, 7, 0}};
    static final float[][] RIGHT = {
        {165, 30, 82, 10, 24, 2}, {78, -10, 68, 28, 8, 1}, {50, 5, 8, 4, 22, 0},
        {-24, 8, -12, 24, 6.5f, 0}, {-10, 12, 2, 28, 6.5f, 0}, {4, 14, 16, 29, 6.5f, 0}, {18, 14, 28, 26, 6.5f, 0},
        {30, -20, -12, -10, 9, 0}, {36, -20, 46, -4, 6.5f, 0}, {49, -17, 56, -2, 6.5f, 0}};

    static void draw(GuiGraphicsExtractor g, PugPay.Payment p, float t) {
        int w = g.guiWidth(), h = g.guiHeight(), tier = tier(p.amount()), color = COLOR[tier];
        float total = length(p.amount()) / 1000f;
        float fade = clamp(Math.min(t * 3, (total - t) * 2));
        float s = Math.min(w / 380f, h / 280f);
        float hit = t - 0.8f; // moment the hands meet

        g.fill(0, 0, w, h, argb(fade * (0.25f + tier * 0.08f), 0x05030C));
        g.pose().pushMatrix();
        g.pose().translate(w / 2f, h / 2f);
        if (hit > 0 && hit < 1.2f)
            g.pose().translate((float) Math.sin(t * 70) * 6 * (1.2f - hit), (float) Math.cos(t * 55) * 4 * (1.2f - hit));
        g.pose().scale(s * 0.5f, s * 0.5f); // draw at half units for smooth edges

        if (hit > 0) {
            for (int k = 0; k < 4; k++) {
                float q = (hit * 0.7f + k * 0.25f) % 1f;
                ring(g, q * 480, q * 300, fade * (1 - q), color);
            }
            for (int i = 0; i < tier * 40; i++) {
                float a = rnd(i) * 6.2832f, v = 90 + rnd(i + 500) * 300, q = hit % 2.5f;
                dot(g, (float) Math.cos(a) * v * q, (float) Math.sin(a) * v * q + 90 * q * q, 1.5f + rnd(i + 900) * 3,
                    argb(fade * (1 - q / 2.5f), i % 3 == 0 ? color : 0xFFD36B));
            }
        }
        if (tier == 0) coinFlip(g, t, hit, fade);
        else if (tier == 1) starComets(g, t, fade);
        else if (tier == 2) fireworks(g, t, fade);
        else if (tier == 3) { // 100M to under 1B: shaking golden hands
            float slide = (1 - smooth(clamp(t / 0.8f))) * 320;
            float shake = hit > 0 ? (float) Math.sin(t * 24) * 16 : 0;
            hand(g, LEFT, -slide, shake, fade);
            hand(g, RIGHT, slide, shake, fade);
            if (hit > 0 && (t % 0.6f) < 0.12f) lightning(g, (int) (t / 0.6f), fade);
        } else { // 1B and up: the fast spinning clock
            g.pose().pushMatrix();
            g.pose().translate(0, -24);
            float grow = 0.72f * smooth(clamp(t / 0.8f));
            g.pose().scale(grow, grow);
            clock(g, t, fade);
            g.pose().popMatrix();
            if (hit > 0 && (t % 0.6f) < 0.12f) lightning(g, (int) (t / 0.6f), fade);
        }
        g.pose().popMatrix();

        // Words, spread further apart to leave room for the clock
        float pop = 1 + Math.max(0, 0.35f - Math.abs(hit)) * 2;
        double shown = p.amount() * clamp(t / 1.6f);
        boolean god = tier == 4;
        text(g, LABEL[tier], w / 2f, h / 2f - (god ? 136 : 108) * s, (god ? 2.4f : 3.2f) * s * pop, argb(fade, color));
        text(g, p.name(), w / 2f, h / 2f - (god ? 108 : 74) * s, 1.9f * s, argb(fade, 0xFFFFFF));
        text(g, "PAID YOU", w / 2f, h / 2f + (god ? 70 : 38) * s, 1.1f * s, argb(fade, 0xCFD6E6));
        text(g, "$" + money(shown), w / 2f, h / 2f + (god ? 84 : 54) * s, 3.2f * s, argb(fade, 0xFFD36B));
        if (god) text(g, "1B CLUB ACHIEVEMENT", w / 2f, h / 2f + 124 * s, 1.1f * s, argb(fade, 0xFFF4C2));
    }

    // PAYMENT: a golden coin drops, spins and lands with a ripple
    static void coinFlip(GuiGraphicsExtractor g, float t, float hit, float fade) {
        float y = -230 + smooth(clamp(t / 0.8f)) * 210;
        float wide = hit > 0.4f ? 52 : Math.abs((float) Math.cos(t * 11)) * 52 + 3;
        oval(g, 0, y, wide, 54, argb(fade, 0x9C6B12));
        oval(g, 0, y, wide * 0.84f, 45, argb(fade, 0xFFD34D));
        oval(g, 0, y, wide * 0.55f, 30, argb(fade, 0xE0A526));
        star(g, 0, y, 24 * wide / 52, t * 0.5f, argb(fade, 0xFFF4C2));
        for (int i = 0; i < 24; i++)
            dot(g, rnd(i) * 500 - 250, 200 - ((t * 60 + rnd(i + 40) * 400) % 400), 2.5f, argb(fade * 0.8f, 0xA64BFF));
    }

    // NICE: a spinning neon star with comets looping around it
    static void starComets(GuiGraphicsExtractor g, float t, float fade) {
        float grow = smooth(clamp(t / 0.8f));
        star(g, 0, -10, 95 * grow, t * 1.6f, argb(fade * 0.5f, 0x2AD4FF));
        star(g, 0, -10, 65 * grow, -t * 2.4f, argb(fade, 0xA64BFF));
        star(g, 0, -10, 30 * grow, t * 4, argb(fade, 0xFFFFFF));
        for (int c = 0; c < 6; c++) {
            for (int k = 0; k < 20; k++) {
                float a = t * 3.4f + c * 1.047f - k * 0.06f;
                float tilt = c * 1.047f;
                float x = (float) Math.cos(a) * 240, y = (float) Math.sin(a) * 70;
                dot(g, x * (float) Math.cos(tilt * 0.15f), y - 10 + x * (float) Math.sin(tilt) * 0.2f, 9 - k * 0.4f,
                    argb(fade * grow * (1 - k / 20f), c % 2 == 0 ? 0x2AD4FF : 0xA64BFF));
            }
        }
    }

    // HUGE: fireworks overhead, a coin fountain and a pulsing gold burst
    static void fireworks(GuiGraphicsExtractor g, float t, float fade) {
        float beat = 1 + (float) Math.sin(t * 8) * 0.12f;
        star(g, 0, -10, 90 * beat * smooth(clamp(t / 0.8f)), t, argb(fade, 0xFFD36B));
        star(g, 0, -10, 55 * beat * smooth(clamp(t / 0.8f)), -t * 2, argb(fade, 0xE08BFF));
        int[] colors = {0xE08BFF, 0xFFD36B, 0x2AD4FF, 0xFF6FAE};
        for (int f = 0; f < 7; f++) {
            float q = t - f * 0.4f;
            if (q < 0) continue;
            q %= 1.6f;
            float cx = rnd(f + 3) * 600 - 300, cy = -rnd(f + 9) * 180 - 40;
            for (int i = 0; i < 40; i++) {
                float a = i * 6.2832f / 40, v = i % 2 == 0 ? 130 : 80;
                dot(g, cx + (float) Math.cos(a) * v * q, cy + (float) Math.sin(a) * v * q + 40 * q * q, 3.5f,
                    argb(fade * (1 - q / 1.6f), colors[f % 4]));
            }
        }
        for (int i = 0; i < 70; i++) {
            float q = (t + rnd(i) * 1.8f) % 1.8f;
            float x = (rnd(i + 60) - 0.5f) * 440 * q, y = 260 - 520 * q + 300 * q * q;
            oval(g, x, y, Math.abs((float) Math.cos(t * 8 + i)) * 9 + 1, 10, argb(fade, 0xFFD34D));
        }
    }

    // Eight pointed star made of glowing spikes
    static void star(GuiGraphicsExtractor g, float x, float y, float size, float spin, int color) {
        for (int i = 0; i < 8; i++) {
            float a = spin + i * 0.7854f, len = i % 2 == 0 ? size : size * 0.55f;
            float ex = x + (float) Math.cos(a) * len, ey = y + (float) Math.sin(a) * len;
            capsule(g, x, y, (x + ex) / 2, (y + ey) / 2, size * 0.13f, color);
            capsule(g, x, y, ex, ey, size * 0.05f, color);
        }
    }

    static float smooth(float v) { return v * v * (3 - 2 * v); }

    // A giant clock spinning fast
    static void clock(GuiGraphicsExtractor g, float t, float fade) {
        oval(g, 0, 0, 205, 205, argb(fade * 0.75f, 0x0E0A24));
        for (int i = 0; i < 60; i++) {
            float a = i * 6.2832f / 60 + t * 2.5f;
            dot(g, (float) Math.cos(a) * 226, (float) Math.sin(a) * 226, i % 5 == 0 ? 7 : 3,
                argb(fade, i % 2 == 0 ? 0x6F8CFF : 0xA64BFF));
        }
        ring(g, 206, 206, fade, 0xCFD6E6);
        for (int i = 1; i <= 12; i++) {
            float a = i * 6.2832f / 12;
            text(g, String.valueOf(i), (float) Math.sin(a) * 176, -(float) Math.cos(a) * 176 - 9, 2, argb(fade, 0xFFFFFF));
        }
        for (int k = 5; k >= 0; k--) // motion blur on the fast hand
            clockHand(g, t * 14 - k * 0.16f, 160, 5, argb(fade * (1 - k / 6f), 0x2AD4FF));
        clockHand(g, t * 3, 110, 9, argb(fade, 0xA64BFF));
    }

    static void clockHand(GuiGraphicsExtractor g, float a, float length, float width, int color) {
        capsule(g, 0, 0, (float) Math.sin(a) * length, -(float) Math.cos(a) * length, width, color);
    }

    static void ring(GuiGraphicsExtractor g, float rx, float ry, float alpha, int color) {
        for (int i = 0; i < 90; i++) {
            float a = i * 6.2832f / 90;
            dot(g, (float) Math.cos(a) * rx, (float) Math.sin(a) * ry, 3, argb(alpha, color));
        }
    }

    static void lightning(GuiGraphicsExtractor g, int seed, float fade) {
        for (int side = -1; side <= 1; side += 2) {
            float x = side * 270, y = -300;
            for (int i = 0; i < 14; i++) {
                float nx = x + rnd(seed * 31 + i + side) * 60 - 30;
                capsule(g, x, y, nx, y + 34, 2, argb(fade, 0xCFF3FF));
                x = nx; y += 34;
            }
        }
    }

    static void hand(GuiGraphicsExtractor g, float[][] parts, float dx, float dy, float fade) {
        for (float[] c : parts) {
            boolean cuff = c[5] == 1;
            float x1 = c[0] + dx, y1 = c[1] + dy, x2 = c[2] + dx, y2 = c[3] + dy, r = c[4];
            capsule(g, x1, y1, x2, y2, r + 2, argb(fade, 0x4A2C05));
            capsule(g, x1, y1, x2, y2, r, argb(fade, cuff ? 0x8D96AD : c[5] == 2 ? 0x17112E : 0xC98A14));
            capsule(g, x1, y1 - r * 0.18f, x2, y2 - r * 0.18f, r * 0.7f, argb(fade, cuff ? 0xCFD6E6 : c[5] == 2 ? 0x2B1F55 : 0xF5BE3A));
            capsule(g, x1, y1 - r * 0.45f, x2, y2 - r * 0.45f, r * 0.22f, argb(fade, cuff ? 0xFFFFFF : c[5] == 2 ? 0x6F52C9 : 0xFFF0B0));
        }
    }

    // Thick line with round ends, filled one row at a time
    static void capsule(GuiGraphicsExtractor g, float x1, float y1, float x2, float y2, float r, int color) {
        float len = (float) Math.hypot(x2 - x1, y2 - y1);
        float nx = len == 0 ? 0 : -(y2 - y1) / len * r, ny = len == 0 ? 0 : (x2 - x1) / len * r;
        float[][] q = {{x1 + nx, y1 + ny}, {x2 + nx, y2 + ny}, {x2 - nx, y2 - ny}, {x1 - nx, y1 - ny}};
        for (int y = (int) Math.floor(Math.min(y1, y2) - r); y <= Math.max(y1, y2) + r; y++) {
            float lo = 1e9f, hi = -1e9f, cy = y + 0.5f;
            float[][] ends = {{x1, y1}, {x2, y2}};
            for (float[] e : ends) {
                float d = r * r - (cy - e[1]) * (cy - e[1]);
                if (d > 0) {
                    lo = Math.min(lo, e[0] - (float) Math.sqrt(d));
                    hi = Math.max(hi, e[0] + (float) Math.sqrt(d));
                }
            }
            for (int i = 0; i < 4; i++) {
                float[] a = q[i], b = q[(i + 1) % 4];
                if ((a[1] <= cy) != (b[1] <= cy)) {
                    float x = a[0] + (cy - a[1]) / (b[1] - a[1]) * (b[0] - a[0]);
                    lo = Math.min(lo, x);
                    hi = Math.max(hi, x);
                }
            }
            if (hi > lo) g.fill(Math.round(lo), y, Math.round(hi), y + 1, color);
        }
    }

    static void oval(GuiGraphicsExtractor g, float x, float y, float rx, float ry, int color) {
        for (int row = (int) -ry; row < ry; row++) {
            float half = rx * (float) Math.sqrt(1 - (row + 0.5f) * (row + 0.5f) / (ry * ry));
            g.fill(Math.round(x - half), Math.round(y) + row, Math.round(x + half), Math.round(y) + row + 1, color);
        }
    }

    static void dot(GuiGraphicsExtractor g, float x, float y, float r, int color) {
        g.fill(Math.round(x - r), Math.round(y - r * 0.5f), Math.round(x + r), Math.round(y + r * 0.5f), color);
        g.fill(Math.round(x - r * 0.5f), Math.round(y - r), Math.round(x + r * 0.5f), Math.round(y + r), color);
    }

    static void text(GuiGraphicsExtractor g, String words, float x, float y, float scale, int color) {
        if ((color >>> 24) < 8) return;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.centeredText(Minecraft.getInstance().font, Component.literal(words).setStyle(FONT), 0, 0, color);
        g.pose().popMatrix();
    }

    static String money(double v) {
        String[] unit = {"", "K", "M", "B", "T"};
        int i = 0;
        while (v >= 1000 && i < 4) { v /= 1000; i++; }
        String n = String.format(java.util.Locale.US, "%.2f", v).replaceAll("\\.?0+$", "");
        return n + unit[i];
    }

    static float clamp(float v) { return Math.max(0, Math.min(1, v)); }
    static float rnd(int i) { double v = Math.sin(i * 12.9898) * 43758.5453; return (float) (v - Math.floor(v)); }
    static int argb(float alpha, int rgb) { return ((int) (clamp(alpha) * 255) << 24) | rgb; }
}
