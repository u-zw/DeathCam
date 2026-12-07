package dev.deathcam;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** F10 settings menu for DeathCam. */
public final class DeathCamSettingsScreen extends Screen {
    private SpeedSlider speedSlider;
    private EditBox speedBox;
    private boolean updatingBox;
    private String lastValidText = "";

    private Button menuKeyButton;
    private Button lostKeyButton;
    private Button returnKeyButton;
    private KeyMapping listening; // the key binding currently waiting for a key press, or null

    public DeathCamSettingsScreen() {
        super(Component.literal("DeathCam Settings"));
    }

    private final java.util.List<net.minecraft.client.gui.components.AbstractWidget> all = new java.util.ArrayList<>();

    private <T extends net.minecraft.client.gui.components.AbstractWidget> T track(T widget) {
        all.add(widget);
        return this.addRenderableWidget(widget);
    }

    /**
     * Makes the menu fit any window: centred when it fits, split into two columns when it is too tall and the window
     * is wide enough, and as a last resort squeezed together (rows may touch, but nothing leaves the screen).
     */
    private void fitToScreen() {
        if (all.isEmpty()) return;
        int top = Integer.MAX_VALUE, bottom = Integer.MIN_VALUE;
        for (var w : all) { top = Math.min(top, w.getY()); bottom = Math.max(bottom, w.getY() + w.getHeight()); }
        final int margin = 6;
        int avail = this.height - margin * 2;
        int total = bottom - top;
        if (total <= avail) { // fits: centre it vertically
            int shift = Math.max(margin, (this.height - total) / 2) - top;
            for (var w : all) w.setY(w.getY() + shift);
            return;
        }
        if (this.width >= 440) { // two columns, split at a row boundary near the middle
            java.util.TreeSet<Integer> rows = new java.util.TreeSet<>();
            for (var w : all) rows.add(w.getY());
            int split = top, best = Integer.MAX_VALUE;
            for (int r : rows) {
                if (r == top) continue;
                int worst = Math.max(r - top, bottom - r);
                if (worst < best) { best = worst; split = r; }
            }
            int colHeight = best;
            int shiftY = Math.max(margin, (this.height - colHeight) / 2) - top;
            for (var w : all) {
                boolean second = w.getY() >= split;
                int y = second ? w.getY() - (split - top) : w.getY();
                w.setY(y + shiftY);
                w.setX(w.getX() + (second ? 112 : -112));
            }
            if (colHeight <= avail) return;
            total = colHeight;
            top = top + shiftY;
        } // else: a narrow window and still too tall: squeeze the rows together below
        double scale = Math.min(1.0, (double) avail / total);
        int base = top;
        for (var w : all) w.setY(margin + (int) Math.round((w.getY() - base) * scale));
    }

    @Override
    protected void init() {
        all.clear();
        listening = null;
        int center = this.width / 2;
        int y = Math.max(6, this.height / 2 - 148);
        final int step = 22;

        // Speed: slider (0-5) plus a type box; both stay in sync and are clamped to 0-5.
        speedSlider = new SpeedSlider(center - 105, y, 140, 20);
        track(speedSlider);

        speedBox = new EditBox(this.font, center + 41, y, 64, 20, Component.literal("Speed"));
        speedBox.setMaxLength(4);
        lastValidText = fmt(DeathCamConfig.speed);
        speedBox.setValue(lastValidText);
        speedBox.setResponder(this::onSpeedTyped);
        track(speedBox);
        y += step;

        // Reanimate: walk on the ground as a ghost instead of flying. Closes the menu so you can play.
        track(Button.builder(
                Component.literal(DeathCam.isGhost() ? "Stop reanimating (back to freecam)" : "Reanimate (walk as a ghost)"),
                button -> {
                    DeathCam.setGhostMode(Minecraft.getInstance(), !DeathCam.isGhost());
                    onClose();
                }).bounds(center - 105, y, 210, 20).build());
        y += step;

        // Second Chance: an extra (client-side) life with hearts and fall damage. Needs Reanimate.
        Button superButton = Button.builder(superLabel(), button -> {
            DeathCam.setSuperLife(!DeathCam.isSuperLife());
            button.setMessage(superLabel());
        }).bounds(center - 105, y, 210, 20).build();
        superButton.active = DeathCam.isGhost();
        track(superButton);
        y += step;

        track(Button.builder(toggleLabel("Smooth movement", DeathCamConfig.smoothMovement), button -> {
            DeathCamConfig.smoothMovement = !DeathCamConfig.smoothMovement;
            DeathCamConfig.save();
            button.setMessage(toggleLabel("Smooth movement", DeathCamConfig.smoothMovement));
        }).bounds(center - 105, y, 210, 20).build());
        y += step;

        track(Button.builder(toggleLabel("HUD", DeathCamConfig.showHud), button -> {
            DeathCamConfig.showHud = !DeathCamConfig.showHud;
            DeathCamConfig.save();
            button.setMessage(toggleLabel("HUD", DeathCamConfig.showHud));
        }).bounds(center - 105, y, 103, 20).build());
        track(Button.builder(toggleLabel("Hand", DeathCamConfig.showHand), button -> {
            DeathCamConfig.showHand = !DeathCamConfig.showHand;
            DeathCamConfig.save();
            button.setMessage(toggleLabel("Hand", DeathCamConfig.showHand));
        }).bounds(center + 2, y, 103, 20).build());
        y += step;

        track(Button.builder(toggleLabel("Death marker", DeathCamConfig.deathMarker), button -> {
            DeathCamConfig.deathMarker = !DeathCamConfig.deathMarker;
            DeathCamConfig.save();
            button.setMessage(toggleLabel("Death marker", DeathCamConfig.deathMarker));
        }).bounds(center - 105, y, 210, 20).build());
        y += step;

        track(Button.builder(toggleLabel("Other ghosts", DeathCamConfig.showOtherGhosts), button -> {
            DeathCamConfig.showOtherGhosts = !DeathCamConfig.showOtherGhosts;
            DeathCamConfig.save();
            button.setMessage(toggleLabel("Other ghosts", DeathCamConfig.showOtherGhosts));
        }).bounds(center - 105, y, 210, 20).build());
        y += step;

        boolean canSpec = DeathCam.canSpectate();
        Button specButton = Button.builder(spectateLabel(canSpec), button -> {
            Minecraft mc = Minecraft.getInstance();
            if (DeathCam.spectated() != null) {
                DeathCam.stopSpectating(mc);
                button.setMessage(spectateLabel(true));
            } else if (DeathCam.spectateByName(mc, spectateBox == null ? "" : spectateBox.getValue())) {
                onClose();
            } else {
                button.setMessage(Component.literal("Player not found nearby"));
            }
        }).bounds(center - 105, y, 210, 20).build();
        specButton.active = canSpec;
        track(specButton);
        y += step;
        spectateBox = new EditBox(this.font, center - 105, y, 210, 20, Component.literal("Player name"));
        spectateBox.setMaxLength(16);
        spectateBox.setHint(Component.literal("Player name"));
        spectateBox.setValue(DeathCam.spectated() != null ? DeathCam.spectated().getName().getString() : lastSpectate);
        spectateBox.setResponder(v -> lastSpectate = v);
        spectateBox.active = canSpec;
        track(spectateBox);
        y += step;

        track(Button.builder(Component.literal("View lost items"), button ->
                Minecraft.getInstance().gui.setScreen(new LostItemsScreen(this))
        ).bounds(center - 105, y, 210, 20).build());
        y += step + 6;

        // Keybinds: click a button, then press the new key (Esc cancels).
        menuKeyButton = Button.builder(Component.empty(), button -> startListening(DeathCam.menuKey()))
                .bounds(center - 105, y, 103, 20).build();
        lostKeyButton = Button.builder(Component.empty(), button -> startListening(DeathCam.lostItemsKey()))
                .bounds(center + 2, y, 103, 20).build();
        track(menuKeyButton);
        track(lostKeyButton);
        returnKeyButton = Button.builder(Component.empty(), button -> startListening(DeathCam.returnKey()))
                .bounds(center - 105, y + step, 210, 20).build();
        track(returnKeyButton);
        refreshKeyButtons();
        y += step * 2;

        track(Button.builder(Component.literal("Reset keybinds"), button -> {
            resetKey(DeathCam.menuKey());
            resetKey(DeathCam.lostItemsKey());
            resetKey(DeathCam.returnKey());
            KeyMapping.resetMapping();
            Minecraft.getInstance().options.save();
            listening = null;
            refreshKeyButtons();
        }).bounds(center - 105, y, 210, 20).build());
        y += step + 6;

        track(Button.builder(Component.literal("Done"), button -> onClose())
                .bounds(center - 105, y, 210, 20).build());
        fitToScreen();
    }

    // ---- keybinds ---------------------------------------------------------------------------------

    private void startListening(KeyMapping key) {
        listening = key;
        refreshKeyButtons();
    }

    private static void resetKey(KeyMapping key) {
        if (key != null) key.setKey(key.getDefaultKey());
    }

    private void refreshKeyButtons() {
        if (menuKeyButton != null) menuKeyButton.setMessage(keyLabel("Menu", DeathCam.menuKey()));
        if (lostKeyButton != null) lostKeyButton.setMessage(keyLabel("Lost items", DeathCam.lostItemsKey()));
        if (returnKeyButton != null) returnKeyButton.setMessage(returnLabel());
    }

    /** Unbound means "use the inventory key", so show which key that currently is. */
    private Component returnLabel() {
        KeyMapping key = DeathCam.returnKey();
        if (key == listening) return Component.literal("Return to death screen: > press a key <");
        if (key.isUnbound()) {
            return Component.literal("Return to death screen: ")
                    .append(Minecraft.getInstance().options.keyInventory.getTranslatedKeyMessage())
                    .append(Component.literal(" (inventory key)"));
        }
        return Component.literal("Return to death screen: ").append(key.getTranslatedKeyMessage());
    }

    private Component keyLabel(String name, KeyMapping key) {
        if (key == listening) return Component.literal(name + ": > press a key <");
        return Component.literal(name + ": ").append(key.getTranslatedKeyMessage());
    }

    // ---- speed ------------------------------------------------------------------------------------

    private static String fmt(double v) {
        return java.math.BigDecimal.valueOf(Math.round(v * 100.0) / 100.0).stripTrailingZeros().toPlainString();
    }

    /** Updates the in-memory speed only; it is written to disk once, when this screen closes. */
    private void setSpeed(double v) {
        DeathCamConfig.speed = Math.round(DeathCamConfig.clamp(v, DeathCamConfig.MIN_SPEED, DeathCamConfig.MAX_SPEED) * 100.0) / 100.0;
    }

    /** Called for every edit of the type box. Out-of-range numbers snap to 0 or 5. */
    private void onSpeedTyped(String text) {
        if (updatingBox) return;

        // EditBox#setFilter doesn't exist in 26.2, so validate here: reject anything that isn't a plain number.
        if (!text.matches("\\d{0,2}(\\.\\d{0,2})?")) {
            updatingBox = true;
            speedBox.setValue(lastValidText);
            updatingBox = false;
            return;
        }
        lastValidText = text;

        double parsed;
        try { parsed = Double.parseDouble(text); }
        catch (NumberFormatException e) { return; } // empty or "." while typing: wait for a real number

        double clamped = DeathCamConfig.clamp(parsed, DeathCamConfig.MIN_SPEED, DeathCamConfig.MAX_SPEED);
        setSpeed(clamped);
        if (clamped != parsed) {
            updatingBox = true;
            lastValidText = fmt(clamped);
            speedBox.setValue(lastValidText);
            updatingBox = false;
        }
        speedSlider.syncFromConfig();
    }

    private final class SpeedSlider extends AbstractSliderButton {
        SpeedSlider(int x, int y, int w, int h) {
            super(x, y, w, h, Component.empty(), DeathCamConfig.speed / DeathCamConfig.MAX_SPEED);
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Component.literal("Freecam speed: " + fmt(this.value * DeathCamConfig.MAX_SPEED)));
        }

        @Override
        protected void applyValue() {
            setSpeed(this.value * DeathCamConfig.MAX_SPEED);
            if (speedBox != null) {
                updatingBox = true;
                lastValidText = fmt(DeathCamConfig.speed);
                speedBox.setValue(lastValidText);
                updatingBox = false;
            }
        }

        void syncFromConfig() {
            this.value = DeathCamConfig.speed / DeathCamConfig.MAX_SPEED;
            updateMessage();
        }
    }

    private static Component superLabel() {
        if (!DeathCam.isGhost()) return Component.literal("Second Chance (needs Reanimate)");
        return Component.literal("Second Chance: " + (DeathCam.isSuperLife() ? "ON" : "OFF"));
    }

    private EditBox spectateBox;
    private static String lastSpectate = "";

    private static Component spectateLabel(boolean canSpec) {
        if (!canSpec) return Component.literal("Spectate (freecam only)");
        var t = DeathCam.spectated();
        return Component.literal(t != null ? "Stop spectating " + t.getName().getString() : "Spectate player");
    }

    private static Component toggleLabel(String name, boolean enabled) {
        return Component.literal(name + ": " + (enabled ? "ON" : "OFF"));
    }

    // ---- input / lifecycle --------------------------------------------------------------------------

    // A focused text box swallows key presses before the key binding system sees them, so we catch keys
    // here, before any widget does: first for rebinding, then for the menu key closing this screen.
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (listening != null) {
            KeyMapping target = listening;
            listening = null;
            if (event.key() != InputConstants.KEY_ESCAPE && event.key() != InputConstants.UNKNOWN.getValue()) {
                if (target == DeathCam.returnKey() && Minecraft.getInstance().options.keyInventory.matches(event)) {
                    target.setKey(InputConstants.UNKNOWN); // same as the inventory key: just follow it, no double binding
                } else {
                    target.setKey(InputConstants.Type.KEYSYM.getOrCreate(event.key()));
                }
                KeyMapping.resetMapping();
                Minecraft.getInstance().options.save();
            }
            refreshKeyButtons();
            return true;
        }
        if (DeathCam.isMenuKey(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }

    @Override
    public void removed() {
        DeathCamConfig.save(); // one disk write instead of one per slider tick / keystroke
        super.removed();
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().gui.setScreen(null);
    }
}
