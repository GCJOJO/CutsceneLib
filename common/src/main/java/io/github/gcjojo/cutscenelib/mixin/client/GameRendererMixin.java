package io.github.gcjojo.cutscenelib.mixin.client;

import com.mojang.blaze3d.platform.Window;
import io.github.gcjojo.cutscenelib.client.editor.ViewportAspect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "getProjectionMatrix", at = @At("RETURN"))
    private void cutscenelib$overrideAspect(double fov, CallbackInfoReturnable<Matrix4f> cir) {
        float target = ViewportAspect.get();

        if(target <= 0f) return;

        Window window = Minecraft.getInstance().getWindow();
        float current = (float) window.getWidth() / (float) window.getHeight();

        Matrix4f m = cir.getReturnValue();
        m.m00(m.m00() * current / target);
    }
}
