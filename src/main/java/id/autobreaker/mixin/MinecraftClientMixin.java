package id.autobreaker.mixin;

import id.autobreaker.AutoBreakerMod;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
    /** Tanpa ini, vanilla membatalkan progres karena tombol serang tidak ditekan. */
    @Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
    private void autobreaker$keepMining(boolean breaking, CallbackInfo ci) {
        if (!breaking && AutoBreakerMod.BREAKER.isMining()) ci.cancel();
    }
}
