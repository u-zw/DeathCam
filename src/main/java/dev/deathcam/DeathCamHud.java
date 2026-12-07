package dev.deathcam;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Freecam information panel plus the Second Chance hearts, hunger, air bubbles and hotbar. These are drawn by
 * the mod itself (from DeathCam's own values and your local gear) because vanilla's versions read the camera
 * entity's player data, which does not work reliably for the client-only ghost body.
 */
public final class DeathCamHud {
    private DeathCamHud() {}

    private static String line1, line2, line3;
    private static long key1;
    private static int key2, key3, lineWidth;
    private static boolean renderErrorLogged;
    private static boolean slotErrorLogged;

    public static void render(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker deltaTracker) {
        try {
            renderInner(graphics, deltaTracker.getGameTimeDeltaPartialTick(false));
        } catch (RuntimeException e) { // a HUD bug must never crash the game
            if (!renderErrorLogged) {
                renderErrorLogged = true;
                System.err.println("[deathcam] HUD drawing failed and was skipped: " + e);
                e.printStackTrace();
            }
        }
    }

    private static void renderInner(GuiGraphicsExtractor graphics, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (!DeathCam.isActive()) return;

        if (DeathCamConfig.deathMarker && mc.gui.screen() == null) drawDeathMarker(graphics, mc, partial);

        if (DeathCam.isSuperLife()) {
            drawSuperLife(graphics, mc);
        }
        if (DeathCam.spectated() != null) drawSpectated(graphics, mc);

        if (!DeathCamConfig.showHud || mc.gui.screen() != null) return;

        Vec3 pos = DeathCam.camera().position();
        Vec3 origin = DeathCam.owner() == null ? pos : DeathCam.owner().position();
        double distance = pos.distanceTo(origin);
        double speed = DeathCam.speed();

        // The text only changes when the rounded numbers do, so format it then instead of three times every frame.
        long k1 = Math.round(pos.x * 10) * 31 + Math.round(pos.y * 10) * 17 + Math.round(pos.z * 10);
        int k2 = (int) Math.round(distance);
        int k3 = (int) Math.round(speed * 100) * 4 + (DeathCam.isGhost() ? 1 : 0) + (DeathCam.isCrouching() ? 2 : 0);
        if (line1 == null || k1 != key1 || k2 != key2 || k3 != key3) {
            key1 = k1; key2 = k2; key3 = k3;
            String mode = DeathCam.isGhost() ? (DeathCam.isCrouching() ? " (ghost, crouching)" : " (ghost)") : "";
            line1 = String.format(java.util.Locale.ROOT, "XYZ: %.1f, %.1f, %.1f", pos.x, pos.y, pos.z);
            line2 = String.format(java.util.Locale.ROOT, "From death: %.0f m", distance);
            line3 = String.format(java.util.Locale.ROOT, "Speed: %.2f%s", speed, mode);
            lineWidth = Math.max(mc.font.width(line1), Math.max(mc.font.width(line2), mc.font.width(line3))) + 12;
        }
        int x = 8;
        int y = 8;
        int width = lineWidth;
        graphics.fill(x - 4, y - 4, x + width, y + 48, 0x90000000);
        graphics.text(mc.font, line1, x, y, 0xFFFFFFFF, true);
        graphics.text(mc.font, line2, x, y + 13, 0xFFFFFFFF, true);
        graphics.text(mc.font, line3, x, y + 26, 0xFFFFFFFF, true);
    }

    private static double smoothLx = Double.NaN, smoothLy = Double.NaN, smoothDist = Double.NaN;

    private static int argb(double alpha, int rgb) {
        int a = (int) Math.max(0, Math.min(255, Math.round(alpha * 255.0)));
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    /** One horizontal slice of the beam with soft, anti-aliased left and right edges (partial pixels get partial alpha). */
    private static void softSpan(GuiGraphicsExtractor g, double left, double right, int y, double alpha, int rgb) {
        if (right - left <= 0.0 || alpha <= 0.004) return;
        int l = (int) Math.floor(left), r = (int) Math.ceil(right);
        if (r - l <= 1) { // thinner than a pixel: one pixel, dimmed by its coverage
            g.fill(l, y, l + 1, y + 1, argb(alpha * Math.max(0.15, right - left), rgb));
            return;
        }
        double covL = 1.0 - (left - l), covR = 1.0 - (r - right);
        if (l + 1 < r - 1) g.fill(l + 1, y, r - 1, y + 1, argb(alpha, rgb));
        g.fill(l, y, l + 1, y + 1, argb(alpha * covL, rgb));
        g.fill(r - 1, y, r, y + 1, argb(alpha * covR, rgb));
    }

    /**
     * A soft red beam that shoots up forever from your dead body, with the distance on it. It is drawn on the HUD from
     * the camera's position and angles, so it shows through walls and from any distance. The beam is drawn one pixel
     * row at a time with anti-aliased edges, a wide soft glow, a bright core and a fade towards the sky, and it
     * breathes gently. The label and the marker at the body glide instead of jumping.
     */
    private static void drawDeathMarker(GuiGraphicsExtractor g, Minecraft mc, float partial) {
        LocalPlayer body = DeathCam.owner();
        Entity cam = mc.getCameraEntity();
        if (body == null || cam == null) return;
        Vec3 eye = cam.getEyePosition(partial);
        double yaw = Math.toRadians(cam.getViewYRot(partial));
        double pitch = Math.toRadians(cam.getViewXRot(partial));
        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw), ry = 0.0, rz = -Math.sin(yaw);
        double ux = ry * fz - rz * fy, uy = rz * fx - rx * fz, uz = rx * fy - ry * fx;

        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();
        double fov = Math.toRadians(mc.options.fov().get());
        double f = (h / 2.0) / Math.tan(fov / 2.0);
        final double near = 0.05;
        final double beamHeight = 2048.0;

        long ms = System.currentTimeMillis();
        double pulse = 0.5 + 0.5 * Math.sin(ms / 500.0); // slow breathing, 0..1

        Vec3 base = body.position();
        double[] a = toCamera(base.subtract(eye), rx, ry, rz, ux, uy, uz, fx, fy, fz);
        double[] b = toCamera(base.add(0.0, beamHeight, 0.0).subtract(eye), rx, ry, rz, ux, uy, uz, fx, fy, fz);
        double distance = base.distanceTo(eye);
        smoothDist = Double.isNaN(smoothDist) || Math.abs(smoothDist - distance) > 30.0
                ? distance : smoothDist + (distance - smoothDist) * 0.3;

        // beam: the part of the line in front of the camera
        if (!(a[2] < near && b[2] < near)) {
            double[] p = a.clone(), q = b.clone();
            if (p[2] < near) { double t = (near - p[2]) / (q[2] - p[2]); for (int i = 0; i < 3; i++) p[i] += (q[i] - p[i]) * t; }
            else if (q[2] < near) { double t = (near - q[2]) / (p[2] - q[2]); for (int i = 0; i < 3; i++) q[i] += (p[i] - q[i]) * t; }
            double sx0 = w / 2.0 + p[0] / p[2] * f, sy0 = h / 2.0 - p[1] / p[2] * f, iz0 = 1.0 / p[2];
            double sx1 = w / 2.0 + q[0] / q[2] * f, sy1 = h / 2.0 - q[1] / q[2] * f, iz1 = 1.0 / q[2];
            double dy = sy1 - sy0;
            if (Math.abs(dy) >= 1.0) {
                double span = b[2] - a[2];
                int ya = (int) Math.floor(Math.max(-2.0, Math.min(sy0, sy1)));
                int yb = (int) Math.ceil(Math.min(h + 2.0, Math.max(sy0, sy1)));
                for (int y = ya; y < yb; y++) {
                    double t = (y + 0.5 - sy0) / dy;
                    if (t < 0.0 || t > 1.0) continue;
                    double sx = sx0 + (sx1 - sx0) * t;
                    double iz = iz0 + (iz1 - iz0) * t;
                    // how high above the body this row is: perspective-correct, from the depth of the row
                    double height;
                    if (Math.abs(span) > 1.0E-6) height = Math.max(0.0, Math.min(1.0, ((1.0 / iz) - a[2]) / span)) * beamHeight;
                    else height = t * beamHeight;
                    double fade = 1.0 - 0.6 * smooth(height / 160.0);   // thins out into the sky
                    double bw = Math.max(1.5, 0.5 * f * iz);            // a beacon beam is about half a block wide
                    double gl = bw * 2.4 + 2.0;                         // outer glow
                    double mid = bw * 1.25;
                    double core = Math.max(1.0, bw * 0.4);
                    double breathe = 0.85 + 0.15 * pulse;
                    softSpan(g, sx - gl / 2, sx + gl / 2, y, 0.10 * fade * breathe, 0xFF2020);
                    softSpan(g, sx - mid / 2, sx + mid / 2, y, 0.38 * fade * breathe, 0xFF2A2A);
                    softSpan(g, sx - core / 2, sx + core / 2, y, 0.85 * fade, 0xFFB0B0);
                }
            }
        }

        // a small glowing diamond where the body lies, when it is in front of you
        if (a[2] > near) {
            double bx = w / 2.0 + a[0] / a[2] * f, by = h / 2.0 - a[1] / a[2] * f;
            int r = 5 + (int) Math.round(pulse);
            if (bx > -20 && bx < w + 20 && by > -20 && by < h + 20) drawDiamond(g, (int) Math.round(bx), (int) Math.round(by), r);
        }

        // the distance, on the beam a few blocks up, or at the edge of the screen when the body is out of view
        double[] label = toCamera(base.add(0.0, 4.0, 0.0).subtract(eye), rx, ry, rz, ux, uy, uz, fx, fy, fz);
        String text = String.format(java.util.Locale.ROOT, "%.0f m", smoothDist);
        int tw = mc.font.width(text);
        double tx, ty;
        boolean offscreen = false;
        if (label[2] > near) {
            tx = w / 2.0 + label[0] / label[2] * f;
            ty = h / 2.0 - label[1] / label[2] * f;
        } else { // behind you: along the bottom edge, on the side it is on
            tx = label[0] >= 0 ? w - 30 : 30;
            ty = h - 30;
            offscreen = true;
        }
        double minX = tw / 2.0 + 8, maxX = w - tw / 2.0 - 8, minY = 14, maxY = h - 28;
        if (tx < minX || tx > maxX || ty < minY || ty > maxY) offscreen = true;
        tx = Math.max(minX, Math.min(maxX, tx));
        ty = Math.max(minY, Math.min(maxY, ty));
        if (Double.isNaN(smoothLx) || Math.abs(smoothLx - tx) > w / 2.0 || Math.abs(smoothLy - ty) > h / 2.0) { smoothLx = tx; smoothLy = ty; }
        else { smoothLx += (tx - smoothLx) * 0.35; smoothLy += (ty - smoothLy) * 0.35; }
        int lx = (int) Math.round(smoothLx), ly = (int) Math.round(smoothLy);

        // label: a soft dark pill with a red accent, so it stays readable over any background
        int x0 = lx - tw / 2 - 5, x1 = lx + tw / 2 + 6, y0 = ly - 3, y1 = ly + 11;
        g.fill(x0 + 1, y0, x1 - 1, y1, 0x88000000);
        g.fill(x0, y0 + 1, x1, y1 - 1, 0x88000000);
        g.fill(x0 + 1, y1 - 1, x1 - 1, y1, argb(0.55 + 0.25 * pulse, 0xFF3030));
        g.text(mc.font, text, lx - tw / 2, ly, 0xFFFFFFFF, true);
        if (offscreen) { // a tiny pointer: which way to turn
            int dir = label[2] > near ? 0 : (label[0] >= 0 ? 1 : -1);
            if (dir != 0) {
                int ax = dir > 0 ? x1 + 3 : x0 - 4;
                g.fill(ax, ly + 2, ax + 1, ly + 7, 0xCCFF4040);
                g.fill(ax + dir, ly + 3, ax + dir + 1, ly + 6, 0xCCFF4040);
            }
        }
    }

    private static double smooth(double x) {
        x = Math.max(0.0, Math.min(1.0, x));
        return x * x * (3.0 - 2.0 * x);
    }

    /** A filled diamond with a soft glow, drawn as one-pixel rows. */
    private static void drawDiamond(GuiGraphicsExtractor g, int cx, int cy, int r) {
        for (int dy = -r - 3; dy <= r + 3; dy++) {
            int glow = r + 3 - Math.abs(dy);
            if (glow > 0) g.fill(cx - glow, cy + dy, cx + glow + 1, cy + dy + 1, 0x22FF2020);
            int half = r - Math.abs(dy);
            if (half < 0) continue;
            g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, 0xDDFF3030);
            int inner = half - 2;
            if (inner >= 0) g.fill(cx - inner, cy + dy, cx + inner + 1, cy + dy + 1, 0xEEFF9090);
        }
        g.fill(cx, cy, cx + 1, cy + 1, 0xFFFFFFFF);
    }

    /** A world-space offset in camera space: x right, y up, z forward. */
    private static double[] toCamera(Vec3 d, double rx, double ry, double rz, double ux, double uy, double uz, double fx, double fy, double fz) {
        return new double[] {
                d.x * rx + d.y * ry + d.z * rz,
                d.x * ux + d.y * uy + d.z * uz,
                d.x * fx + d.y * fy + d.z * fz };
    }

    // The heart from your picture, 9x9. K = black outline, R = bright red, M = mid red, D = dark red.
    private static final String[] HEART = {
        "..KK.KK..",
        ".KRRKRRK.",
        "KRDRRRDRK",
        "KRDDRDDRK",
        "KMRDRDRMK",
        ".KMRRRMK.",
        "..KMRMK..",
        "...KMK...",
        "....K...."
    };
    private static final int BLACK = 0xFF000000;
    private static final int RED = 0xFFFF1313;
    private static final int MID_RED = 0xFFBB1313;
    private static final int DARK_RED = 0xFF600707;
    private static final int EMPTY = 0xFF2A2A2A;
    private static final int PALE = 0xFFFFC8C8;
    private static long lastHealthTime, blinkUntil;
    private static int lastHealth, displayHealth;

    private static void drawSuperLife(GuiGraphicsExtractor g, Minecraft mc) {
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();

        if (DeathCam.isBlind()) g.fill(0, 0, w, h, 0xB0000000); // Blindness: the world goes dark

        int hurt = DeathCam.hurtTicks();
        if (hurt > 0) { // brief red flash when you take damage
            int alpha = Math.min(100, hurt * 10);
            g.fill(0, 0, w, h, (alpha << 24) | 0xC01010);
        }

        // Vanilla's hit animation on the old heart textures: the heart outlines blink white for a second, the hearts you
        // just lost show pale until the blink ends, and the whole bar jitters while you are at two hearts or less.
        long now = mc.level == null ? 0L : mc.level.getGameTime();
        int health = (int) Math.ceil(DeathCam.superHealth());
        if (health < lastHealth && hurt > 0) { lastHealthTime = now; blinkUntil = now + 20; }
        else if (health > lastHealth && hurt > 0) { lastHealthTime = now; blinkUntil = now + 10; }
        if (now - lastHealthTime > 20L) { lastHealth = health; displayHealth = health; lastHealthTime = now; }
        lastHealth = health;
        boolean blink = blinkUntil > now && ((blinkUntil - now) / 3L) % 2L == 1L;
        int hearts = (int) Math.round(DeathCam.superMaxHealth() / 2.0);
        double hp = DeathCam.superHealth();
        int x0 = w / 2 - 91;
        int y0 = h - 39;
        boolean shake = health <= 4;
        for (int i = 0; i < hearts; i++) {
            double filled = Math.max(0, Math.min(2, hp - i * 2)); // 0, 1 (half) or 2 (full)
            int redCols = filled >= 2 ? 9 : filled >= 1 ? 5 : 0;
            int paleCols = 0;
            if (blink) { // the part of this heart you had a moment ago
                double before = Math.max(0, Math.min(2, displayHealth - i * 2));
                paleCols = before >= 2 ? 9 : before >= 1 ? 5 : 0;
            }
            int rowY = y0 - (i / 10) * 10; // more than ten hearts (Health Boost) wrap onto a row above
            int y = shake ? rowY + (int) (Math.random() * 2.0) : rowY;
            drawHeart(g, x0 + (i % 10) * 8, y, redCols, paleCols, blink);
        }
        // Absorption: golden hearts on the rows above your health
        double absorb = DeathCam.superAbsorb();
        if (absorb > 0.0) {
            int goldHearts = (int) Math.ceil(absorb / 2.0);
            int firstRow = (hearts + 9) / 10;
            for (int i = 0; i < goldHearts; i++) {
                boolean half = i == goldHearts - 1 && absorb - i * 2 < 2.0;
                drawArt(g, HEART, x0 + (i % 10) * 8, y0 - (firstRow + i / 10) * 10, 0, half ? 5 : 9, DeathCamHud::goldHeart);
            }
        }
        drawEffects(g, mc, w);
        // The reload indicator is the game's own now (see DeathCam#tickAttackRecharge).
        // the hunger bar is vanilla's own now (see DeathCam#syncFoodData)
        // The hotbar and the drowning bubbles are vanilla's own now (see ReanimateHudMixin and DeathCam#endTick).
    }

    // ---- hunger, air and hotbar (vanilla layout, drawn by us) ----------------------------------------

    private interface Shade { int at(char ch, boolean filled); }

    // Hunger icons, copied pixel for pixel from the reference pictures (9x9). K = outline.
    private static final String[] FOOD_FULL = {
        "..KK.....",
        ".KabK....",
        "KahroK...",
        "KbromoK..",
        ".KdtmmK..",
        "..KdttK..",
        "...KKKWKK",
        "......KWK",
        "......KK."
    };
    private static final String[] FOOD_HALF = {
        "..KK.....",
        ".KgRK....",
        "KgPDRK...",
        "KggSDBK..",
        ".KgRRNK..",
        "..KgFMK..",
        "...KKKEKK",
        "......KVK",
        "......KK."
    };
    // Air bubbles, drawn after the vanilla look: black outline, bright blue ring with lighter right/bottom edge,
    // dark blue middle, white highlight top left. Burst slots are small dark circles.
    private static final String[] BUBBLE = {
        "...KKK...",
        "..KBBLK..",
        ".KBWWDLK.",
        "KBWDDDDLK",
        "KBDDDDDLK",
        "KBDDDDDLK",
        ".KBDDDLK.",
        "..KLLLK..",
        "...KKK..."
    };
    private static final String[] BUBBLE_EMPTY = {
        ".........",
        ".........",
        "...KKK...",
        "..KGGGK..",
        "..KGGGK..",
        "..KGGGK..",
        "...KKK...",
        ".........",
        "........."
    };

    /** Draws a 9x9 pixel picture. Columns from fromCol on (up to toCol) are "filled"; the rest use the empty look. */
    private static void drawArt(GuiGraphicsExtractor g, String[] art, int x, int y, int fromCol, int toCol, Shade shade) {
        for (int row = 0; row < art.length; row++) {
            String line = art[row];
            int col = 0;
            while (col < line.length()) {
                char ch = line.charAt(col);
                if (ch == '.') { col++; continue; }
                boolean filled = col >= fromCol && col < toCol;
                int color = shade.at(ch, filled);
                int start = col;
                while (col < line.length() && line.charAt(col) != '.'
                        && shade.at(line.charAt(col), col >= fromCol && col < toCol) == color) col++;
                g.fill(x + start, y + row, x + col, y + row + 1, color);
            }
        }
    }

    private static int foodPix(char ch, boolean filled) {
        return switch (ch) {
            case 'K' -> BLACK;
            // full drumstick
            case 'a' -> 0xFFCF3736;
            case 'b' -> 0xFFB71C1C;
            case 'h' -> 0xFFFF8B80;
            case 'r' -> 0xFFD60000;
            case 'o' -> 0xFFB57001;
            case 'm' -> 0xFF9C6901;
            case 'd' -> 0xFF684600;
            case 't' -> 0xFF855900;
            case 'W' -> 0xFFFFFFFF;
            // half-empty drumstick
            case 'g' -> 0xFF282828;
            case 'R' -> 0xFFB21818;
            case 'P' -> 0xFFE8C4A4;
            case 'D' -> 0xFFD42A2A;
            case 'S' -> 0xFFD7977B;
            case 'B' -> 0xFFB98458;
            case 'N' -> 0xFF9D6E44;
            case 'F' -> 0xFF603C1A;
            case 'M' -> 0xFF7B502D;
            case 'E' -> 0xFFE2D5A9;
            case 'V' -> 0xFFFEF7DB;
            default -> EMPTY;
        };
    }

    private static int emptyFoodPix(char ch, boolean filled) {
        return ch == 'K' ? BLACK : 0xFF282828;
    }

    private static int airShade(char ch, boolean filled) {
        return switch (ch) {
            case 'K' -> 0xFF000A1E;
            case 'B' -> 0xFF2995E4;
            case 'L' -> 0xFF75B8E3;
            case 'D' -> 0xFF0A4A76;
            case 'W' -> 0xFFD9F3FF;
            case 'G' -> 0xFF3A3F4A;
            default -> 0xFF2995E4;
        };
    }

    /**
     * Attack-recharge indicator in the style of vanilla's: a 16x4 bar just under the crosshair (same spot as
     * vanilla's), dark outline, grey track, and a glossy white fill that grows left to right. Hidden when full.
     */
    private static void drawSwingCooldown(GuiGraphicsExtractor g, int w, int h) {
        float charge = DeathCam.swingCharge();
        if (charge >= 1.0F) return;
        int x = w / 2 - 8;
        int y = h / 2 - 7 + 16;
        g.fill(x, y, x + 16, y + 4, 0xFF000000);                 // outline (top, bottom and end caps)
        g.fill(x + 1, y + 1, x + 15, y + 3, 0xFF5A5A5A);         // empty track
        int filled = (int) (charge * 14.0F);
        if (filled > 0) {
            g.fill(x + 1, y + 1, x + 1 + filled, y + 2, 0xFFFFFFFF);  // bright top row
            g.fill(x + 1, y + 2, x + 1 + filled, y + 3, 0xFFC4C4C4);  // softer bottom row
        }
    }

    private static void drawFood(GuiGraphicsExtractor g, int w, int h) {
        int food = DeathCam.superFood();
        int xRight = w / 2 + 91;
        for (int i = 0; i < 10; i++) {
            int x = xRight - i * 8 - 9;
            if (food >= 2 * i + 2) drawArt(g, FOOD_FULL, x, h - 39, 0, 9, DeathCamHud::foodPix);
            else if (food == 2 * i + 1) drawArt(g, FOOD_HALF, x, h - 39, 0, 9, DeathCamHud::foodPix);
            else drawArt(g, FOOD_HALF, x, h - 39, 0, 9, DeathCamHud::emptyFoodPix);
        }
    }

    private static void drawAir(GuiGraphicsExtractor g, int w, int h) {
        int air = DeathCam.superAir();
        int max = DeathCam.superAirMax();
        if (air >= max && !DeathCam.isHeadUnderwater()) return; // bubbles only show when diving or just surfaced
        int bubbles = Math.max(0, Math.min(10, (int) Math.ceil(air * 10.0 / max)));
        int xRight = w / 2 + 91;
        for (int i = 0; i < 10; i++) {
            drawArt(g, i < bubbles ? BUBBLE : BUBBLE_EMPTY, xRight - i * 8 - 9, h - 49, 0, 9, DeathCamHud::airShade);
        }
    }

    /** The hotbar shows your local copy of the items you lost; the selection follows the number keys and scroll wheel. */
    private static void drawHotbar(GuiGraphicsExtractor g, Minecraft mc, int w, int h) {
        LocalPlayer owner = DeathCam.owner();
        if (owner == null) return;
        int x = w / 2 - 91;
        int y = h - 22;
        // Matches the reference screenshot: near-black outline, a light bevel around each slot, dark slate interior,
        // and a bright framed selection square that is a little bigger than the other slots.
        final int outline = 0xFF1B261D;
        g.fill(x - 1, y - 1, x + 183, y + 23, outline);
        int selected = owner.getInventory().getSelectedSlot();
        for (int i = 0; i < 9; i++) {
            int cx = x + 1 + i * 20;
            int cy = y + 1;
            g.fill(cx, cy, cx + 20, cy + 20, outline);                       // separator / outline
            g.fill(cx + 1, cy + 1, cx + 19, cy + 19, 0xFF7E847F);            // bevel (lower right, a bit darker)
            g.fill(cx + 1, cy + 1, cx + 18, cy + 2, 0xFFA0A29D);             // bevel top highlight
            g.fill(cx + 1, cy + 1, cx + 2, cy + 18, 0xFFA0A29D);             // bevel left highlight
            g.fill(cx + 2, cy + 2, cx + 18, cy + 18, 0xFF3E4944);            // slot interior
        }
        int selX = x + 3 + selected * 20;
        int selY = y + 3;
        g.fill(selX - 4, selY - 4, selX + 20, selY + 20, 0xFF0A0F1A);        // selection: dark outer edge
        g.fill(selX - 3, selY - 3, selX + 19, selY + 19, 0xFFE4F4F4);        // bright rim
        g.fill(selX - 2, selY - 2, selX + 18, selY + 18, 0xFFA7B8A8);        // light grey ring
        g.fill(selX - 1, selY - 1, selX + 17, selY + 17, 0xFF63705D);        // shaded inner edge
        g.fill(selX, selY, selX + 16, selY + 16, 0xFF3E4944);                // slot interior
        for (int i = 0; i < 9; i++) {
            // each slot is drawn on its own: one stack that fails to draw must not hide the other eight
            try {
                ItemStack stack = owner.getInventory().getItem(i);
                if (stack == null || stack.isEmpty() || stack.getCount() <= 0) continue;
                int sx = x + 3 + i * 20;
                g.item(stack, sx, y + 3);
                g.itemDecorations(mc.font, stack, sx, y + 3);
            } catch (RuntimeException e) {
                if (!slotErrorLogged) {
                    slotErrorLogged = true;
                    System.err.println("[deathcam] hotbar slot " + i + " failed to draw: " + e);
                    e.printStackTrace();
                }
            }
        }
    }

    /** redCols = columns (from the left) shown red; paleCols = extra columns shown pale (hearts just lost); the rest are empty. */
    private static void drawHeart(GuiGraphicsExtractor g, int x, int y, int redCols, int paleCols, boolean flash) {
        int empty = flash ? 0xFFFFFFFF : EMPTY;
        for (int row = 0; row < HEART.length; row++) {
            String line = HEART[row];
            for (int col = 0; col < line.length(); col++) {
                char ch = line.charAt(col);
                if (ch == '.') continue;
                int color = col < redCols ? colorOf(ch, true, empty) : (col < paleCols && ch != 'K' ? PALE : colorOf(ch, false, empty));
                g.fill(x + col, y + row, x + col + 1, y + row + 1, color);
            }
        }
    }

    /** What the player you are spectating holds: their name, the item's name and both hands as item icons. */
    private static void drawSpectated(GuiGraphicsExtractor g, Minecraft mc) {
        var target = DeathCam.spectated();
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        net.minecraft.world.item.ItemStack main = target.getMainHandItem(), off = target.getOffhandItem();
        String name = "Spectating " + target.getName().getString();
        String item = main.isEmpty() ? "Empty hand" : main.getHoverName().getString();
        int cx = w / 2, y = h - 92;
        int tw = Math.max(mc.font.width(name), mc.font.width(item));
        g.fill(cx - tw / 2 - 6, y - 4, cx + tw / 2 + 6, y + 22, 0x90000000);
        g.text(mc.font, name, cx - mc.font.width(name) / 2, y, 0xFFFFFFFF, true);
        g.text(mc.font, item, cx - mc.font.width(item) / 2, y + 11, main.isEmpty() ? 0xFFAAAAAA : 0xFFFFE080, true);
    }

    private static int goldHeart(char ch, boolean filled) {
        if (ch == 'K') return BLACK;
        if (!filled) return EMPTY;
        return switch (ch) {
            case 'M' -> 0xFFC49A00;
            case 'D' -> 0xFF7A5A00;
            default -> 0xFFF2C800;
        };
    }

    /** The potion-effect list, top right like vanilla: a colour chip, the name with its level, and the time left. */
    private static void drawEffects(GuiGraphicsExtractor g, Minecraft mc, int w) {
        java.util.List<DeathCam.EffectLine> lines = DeathCam.effectLines();
        if (lines.isEmpty()) return;
        boolean dim = (System.currentTimeMillis() / 300L) % 2L == 0L;
        int y = 6;
        for (DeathCam.EffectLine line : lines) {
            int tw = mc.font.width(line.text);
            int x1 = w - 6, x0 = x1 - tw - 15;
            g.fill(x0, y, x1, y + 13, 0x90000000);
            g.fill(x0 + 3, y + 3, x0 + 10, y + 10, 0xFF000000);
            g.fill(x0 + 4, y + 4, x0 + 9, y + 9, 0xFF000000 | line.rgb);
            int color = line.expiring && dim ? 0xFF909090 : line.good ? 0xFFFFFFFF : 0xFFFFB4B4;
            g.text(mc.font, line.text, x0 + 13, y + 3, color, true);
            y += 15;
        }
    }

    private static int colorOf(char ch, boolean filled, int empty) {
        if (ch == 'K') return BLACK;
        if (!filled) return empty;
        return switch (ch) {
            case 'M' -> MID_RED;
            case 'D' -> DARK_RED;
            default -> RED;
        };
    }
}
