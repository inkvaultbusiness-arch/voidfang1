package ink.voidfang;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;

public class VoidfangClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.voidfang.ultimate",
                InputConstants.KEY_R, KeyMapping.Category.register(Voidfang.id("main"))));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.consumeClick()) {
                if (client.player != null && !Cutscene.active()) ClientPlayNetworking.send(new Net.Cast());
            }
            Cutscene.tick(client);
        });
        ClientPlayNetworking.registerGlobalReceiver(Net.Play.TYPE, (payload, context) -> Cutscene.start(context.client(), payload.targetId()));
        HudElementRegistry.addLast(Voidfang.id("cutscene"), (graphics, delta) ->
                Overlay.draw(graphics, delta.getGameTimeDeltaPartialTick(false)));
    }
}
