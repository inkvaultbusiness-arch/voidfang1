package ink.voidfang;

import com.mojang.blaze3d.platform.InputConstants;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.enums.PlayState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class VoidfangClient implements ClientModInitializer {
    private static final Identifier LAYER = Voidfang.id("ultimate");

    @Override
    public void onInitializeClient() {
        Minecraft client = Minecraft.getInstance();
        KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.voidfang.ultimate",
                InputConstants.KEY_R, KeyMapping.Category.register(Voidfang.id("main"))));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) {
                if (mc.player != null && !Cutscene.active()) ClientPlayNetworking.send(new Net.Cast());
            }
            Cutscene.tick(mc);
        });
        ClientPlayNetworking.registerGlobalReceiver(Net.Play.TYPE, (payload, context) -> {
            Minecraft mc = context.client();
            if (mc.level == null) return;
            if (mc.level.getEntity(payload.casterId()) instanceof Avatar avatar
                    && PlayerAnimationAccess.getPlayerAnimationLayer(avatar, LAYER) instanceof PlayerAnimationController controller) {
                controller.triggerAnimation(Voidfang.id("ult"));
            }
            if (mc.player != null && mc.player.getId() == payload.casterId()) Cutscene.start(mc, payload.targetId());
        });
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER, 1500,
                avatar -> new PlayerAnimationController(avatar, (controller, data, setter) -> PlayState.STOP));
        HudElementRegistry.addLast(Voidfang.id("cutscene"), graphics ->
                Overlay.draw(graphics, client.getDeltaTracker().getGameTimeDeltaPartialTick(false)));
    }
}
