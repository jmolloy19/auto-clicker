package jmolloy.autoclicker.client.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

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
}
