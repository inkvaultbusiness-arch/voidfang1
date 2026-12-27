package ink.voidfang.mixin;

import ink.voidfang.Cutscene;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow protected abstract void setPosition(Vec3 position);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void voidfang$cinematic(CallbackInfo ci) {
        Cutscene.Shot shot = Cutscene.shot(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
        if (shot == null) return;
        setRotation(shot.yaw(), shot.pitch());
        setPosition(shot.pos());
    }
}
