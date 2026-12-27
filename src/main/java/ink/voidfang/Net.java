package ink.voidfang;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class Net {
    /** Client asks to use the ultimate. */
    public record Cast() implements CustomPacketPayload {
        public static final Type<Cast> TYPE = new Type<>(Voidfang.id("cast"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Cast> CODEC = StreamCodec.unit(new Cast());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** Server tells the caster to play the cutscene. */
    public record Play(int casterId, int targetId) implements CustomPacketPayload {
        public static final Type<Play> TYPE = new Type<>(Voidfang.id("play"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Play> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Play::casterId, ByteBufCodecs.VAR_INT, Play::targetId, Play::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(Cast.TYPE, Cast.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(Play.TYPE, Play.CODEC);
    }
}
