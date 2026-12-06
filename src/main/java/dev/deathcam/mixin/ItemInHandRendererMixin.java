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

    @Inject(method = "submitHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void deathcam$showHandsForThisFrame(CallbackInfo ci) {
        deathcam$restoreAfterRender = DeathCam.isActive();
        if (!deathcam$restoreAfterRender) return;

        if (!DeathCamConfig.showHand) { // the menu's "Hand" switch is off: draw no hand or held item in freecam
            deathcam$restoreAfterRender = false;
            ci.cancel();
            return;
        }

        DeathCam.neutralizeHandSway(); // otherwise held items slide sideways as you turn (see DeathCam)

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
    }

    @Inject(method = "submitHandsWithItems", at = @At("RETURN"))
    private void deathcam$restoreHandStateAfterRender(CallbackInfo ci) {
        if (!deathcam$restoreAfterRender) return;

        mainHandHeight = deathcam$savedMainHandHeight;
        oMainHandHeight = deathcam$savedOldMainHandHeight;
        if (deathcam$swappedItem && deathcam$itemField != null) {
            try { deathcam$itemField.set(this, deathcam$savedMainHandItem); } catch (ReflectiveOperationException | RuntimeException ignored) { }
        }
        deathcam$swappedItem = false;
        offHandHeight = deathcam$savedOffHandHeight;
        oOffHandHeight = deathcam$savedOldOffHandHeight;
        deathcam$restoreAfterRender = false;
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
