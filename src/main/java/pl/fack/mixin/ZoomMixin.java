package pl.fack.mixin;

import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.fack.FackClient;

@Mixin(GameRenderer.class)
public class ZoomMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void fack$zoom(Camera camera, float delta, boolean changing, CallbackInfoReturnable<Float> cir) {
        if (changing) cir.setReturnValue(cir.getReturnValue() * FackClient.zoomFactor());
    }
}
