package dev.deathcam.mixin;

import dev.deathcam.DeathCam;
import dev.deathcam.DeathCamConfig;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps the dead player's first-person hands visible only while the hand-render
 * method is building this frame. The real equip-progress fields are restored
 * immediately afterward, so vanilla attack/swing animation remains untouched.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Shadow private float mainHandHeight;
    @Shadow private float oMainHandHeight;
    @Shadow private float offHandHeight;
    @Shadow private float oOffHandHeight;

    @Unique private float deathcam$savedMainHandHeight;
    @Unique private float deathcam$savedOldMainHandHeight;
    @Unique private float deathcam$savedOffHandHeight;
    @Unique private float deathcam$savedOldOffHandHeight;
    @Unique private static java.lang.reflect.Field deathcam$itemField;
    @Unique private static boolean deathcam$itemFieldLooked;
    @Unique private ItemStack deathcam$savedMainHandItem;
    @Unique private boolean deathcam$swappedItem;
    @Unique private boolean deathcam$restoreAfterRender;
    @Unique private boolean deathcam$usedOwner;
    @Unique private static java.lang.reflect.Field deathcam$offField;
    @Unique private static boolean deathcam$offFieldLooked;
    @Unique private ItemStack deathcam$savedOffItem;
    @Unique private boolean deathcam$swappedOff;

    @Inject(method = "submitHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void deathcam$showHandsForThisFrame(CallbackInfo ci) {
        deathcam$restoreAfterRender = DeathCam.isActive();
        if (!deathcam$restoreAfterRender) return;

        if (!DeathCamConfig.showHand && !DeathCam.isGhost()) { // the menu's "Hand" switch is off: no hand in plain freecam (Reanimate / Second Chance always show it)
            deathcam$restoreAfterRender = false;
            ci.cancel();
            return;
        }

        DeathCam.neutralizeHandSway(); // otherwise held items slide sideways as you turn (see DeathCam)
        deathcam$usedOwner = (DeathCam.isSuperLife() && DeathCam.beginOwnerUse()) // eating / drinking / bow-pull pose for this frame
                | DeathCam.beginSpectatorMirror(); // spectating: their swings and item use

        // Second Chance: the game's own hand animation (swing, dip while the attack recharges, equip). The attack
        // recharge is fed to the player by DeathCam, so nothing needs forcing here.
        if (DeathCam.isSuperLife()) {
            // If the game's own equip animation is stuck lowered (the hand sits off screen), borrow the mod's own
            // equip animation for this frame so the hand always comes up. Otherwise the game's animation is used.
            if (mainHandHeight < 0.05F && oMainHandHeight < 0.05F && DeathCam.handAnimating() && deathcam$itemField() != null) {
                deathcam$savedMainHandHeight = mainHandHeight;
                deathcam$savedOldMainHandHeight = oMainHandHeight;
                deathcam$savedOffHandHeight = offHandHeight;
                deathcam$savedOldOffHandHeight = oOffHandHeight;
                try {
                    deathcam$savedMainHandItem = (ItemStack) deathcam$itemField.get(this);
                    deathcam$itemField.set(this, DeathCam.handShown());
                    deathcam$swappedItem = true;
                } catch (ReflectiveOperationException | RuntimeException e) {
                    deathcam$itemField = null;
                    deathcam$swappedItem = false;
                }
                mainHandHeight = DeathCam.handHeight();
                oMainHandHeight = DeathCam.oldHandHeight();
                return; // restored after rendering
            }
            deathcam$restoreAfterRender = false;
            return;
        }

        deathcam$savedMainHandHeight = mainHandHeight;
        deathcam$savedOldMainHandHeight = oMainHandHeight;
        deathcam$savedOffHandHeight = offHandHeight;
        deathcam$savedOldOffHandHeight = oOffHandHeight;

        // Use fully equipped values only for this render pass. Swing progress
        // is still read from the player normally and therefore animates as usual.
        deathcam$swappedItem = false;
        if (DeathCam.handAnimating() && deathcam$itemField() != null) { // our own equip animation: lower, swap, raise
            try {
                deathcam$savedMainHandItem = (ItemStack) deathcam$itemField.get(this);
                deathcam$itemField.set(this, DeathCam.handShown());
                mainHandHeight = DeathCam.handHeight();
                oMainHandHeight = DeathCam.oldHandHeight();
                deathcam$swappedItem = true;
            } catch (ReflectiveOperationException | RuntimeException e) {
                deathcam$itemField = null;
            }
        }
        if (!deathcam$swappedItem) {
            mainHandHeight = 1.0F;
            oMainHandHeight = 1.0F;
            if (deathcam$itemField() != null) { // plain freecam: show what is really in hand, never a stale item
                try {
                    deathcam$savedMainHandItem = (ItemStack) deathcam$itemField.get(this);
                    deathcam$itemField.set(this, DeathCam.currentHandItem());
                    deathcam$swappedItem = true;
                } catch (ReflectiveOperationException | RuntimeException e) {
                    deathcam$itemField = null;
                }
            }
        }
        offHandHeight = 1.0F;
        oOffHandHeight = 1.0F;
        ItemStack theirOff = DeathCam.spectatedOffhand(); // spectating: their off hand as well
        if (theirOff != null && deathcam$offField() != null) {
            try {
                deathcam$savedOffItem = (ItemStack) deathcam$offField.get(this);
                deathcam$offField.set(this, theirOff);
                deathcam$swappedOff = true;
            } catch (ReflectiveOperationException | RuntimeException e) {
                deathcam$offField = null;
            }
        }
    }

    @Inject(method = "submitHandsWithItems", at = @At("RETURN"))
    private void deathcam$restoreHandStateAfterRender(CallbackInfo ci) {
        if (deathcam$usedOwner) { DeathCam.endOwnerUse(); DeathCam.endSpectatorMirror(); deathcam$usedOwner = false; }
        if (!deathcam$restoreAfterRender) return;

        mainHandHeight = deathcam$savedMainHandHeight;
        oMainHandHeight = deathcam$savedOldMainHandHeight;
        if (deathcam$swappedItem && deathcam$itemField != null) {
            try { deathcam$itemField.set(this, deathcam$savedMainHandItem); } catch (ReflectiveOperationException | RuntimeException ignored) { }
        }
        deathcam$swappedItem = false;
        if (deathcam$swappedOff && deathcam$offField != null) {
            try { deathcam$offField.set(this, deathcam$savedOffItem); } catch (ReflectiveOperationException | RuntimeException ignored) { }
        }
        deathcam$swappedOff = false;
        offHandHeight = deathcam$savedOffHandHeight;
        oOffHandHeight = deathcam$savedOldOffHandHeight;
        deathcam$restoreAfterRender = false;
    }

    @Unique
    private java.lang.reflect.Field deathcam$offField() {
        if (!deathcam$offFieldLooked) {
            deathcam$offFieldLooked = true;
            try {
                java.lang.reflect.Field f = ItemInHandRenderer.class.getDeclaredField("offHandItem");
                f.setAccessible(true);
                if (f.getType() == ItemStack.class) deathcam$offField = f;
            } catch (ReflectiveOperationException | RuntimeException ignored) { }
        }
        return deathcam$offField;
    }

    @Unique
    private java.lang.reflect.Field deathcam$itemField() {
        if (!deathcam$itemFieldLooked) { // looked up by name, so a renamed field only loses the equip animation
            deathcam$itemFieldLooked = true;
            try {
                java.lang.reflect.Field f = ItemInHandRenderer.class.getDeclaredField("mainHandItem");
                f.setAccessible(true);
                if (f.getType() == ItemStack.class) deathcam$itemField = f;
            } catch (ReflectiveOperationException | RuntimeException ignored) { }
        }
        return deathcam$itemField;
    }
}
