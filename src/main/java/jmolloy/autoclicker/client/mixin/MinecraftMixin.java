package jmolloy.autoclicker.client.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import jmolloy.autoclicker.client.AutoClickerClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Shadow
    @Final
    public Options options;

    @Shadow
    public LocalPlayer player;

    @Shadow
    private int rightClickDelay;

    @Shadow
    private void startUseItem() {
        throw new AssertionError();
    }

    @Shadow
    private void pick(float partialTick) {
        throw new AssertionError();
    }

    /**
     * The game handles all attacks before all uses, and ignores uses while a block is being broken. An attack that
     * starts breaking a block would therefore stop every use in the same tick, so handle the uses first.
     */
    @Inject(method = "handleKeybinds",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;startAttack()Z"))
    private void autoclicker$useBeforeAttack(CallbackInfo ci) {
        if (!AutoClickerClient.shouldUseBeforeAttack()) {
            return;
        }
        // The same steps that the game takes after the attacks. It won't repeat them, as they use up the clicks and
        // start the delay.
        while (options.keyUse.consumeClick()) {
            startUseItem();
        }
        if (options.keyUse.isDown() && rightClickDelay == 0 && !player.isUsingItem()) {
            startUseItem();
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"))
    private void autoclicker$aimBeforeUse(CallbackInfo ci) {
        autoclicker$updateAim();
    }

    @Inject(method = "startAttack", at = @At("HEAD"))
    private void autoclicker$aimBeforeAttack(CallbackInfoReturnable<Boolean> cir) {
        autoclicker$updateAim();
    }

    /**
     * The game only works out what the player is aiming at once before it handles a tick's clicks. If enabled, do it
     * again for every click, so that each one sees what the clicks before it changed, such as a block just placed.
     */
    @Unique
    private void autoclicker$updateAim() {
        if (AutoClickerClient.CONFIG.active && AutoClickerClient.CONFIG.updateAimEveryClick) {
            pick(1f);
        }
    }
}
