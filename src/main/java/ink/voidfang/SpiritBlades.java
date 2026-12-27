package ink.voidfang;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.UUID;

/** Giant phantom katanas, made from vanilla item display entities so they need no custom entity. */
final class SpiritBlades {
    private static String tag(UUID caster) {
        return "voidfang_" + caster.toString().replace("-", "");
    }

    private static void run(ServerLevel level, String command) {
        level.getServer().getCommands().performPrefixedCommand(
                level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput(), command);
    }

    /** A blade hanging point-down. The extra tag separates the big one from the ring. */
    static void summon(ServerLevel level, UUID caster, String kind, Vec3 at, float scale) {
        run(level, String.format(Locale.ROOT,
                "summon minecraft:item_display %.2f %.2f %.2f {Tags:[\"%s\",\"%s_%s\"],item:{id:\"voidfang:void_katana\",count:1},"
                        + "brightness:{sky:15,block:15},view_range:4f,teleport_duration:6,"
                        + "transformation:{translation:[0f,0f,0f],left_rotation:[0f,0f,1f,0f],scale:[%.1ff,%.1ff,%.1ff],right_rotation:[0f,0f,0f,1f]}}",
                at.x, at.y, at.z, tag(caster), tag(caster), kind, scale, scale, scale));
    }

    static void plunge(ServerLevel level, UUID caster, String kind, Vec3 to) {
        run(level, String.format(Locale.ROOT, "tp @e[type=minecraft:item_display,tag=%s_%s] %.2f %.2f %.2f",
                tag(caster), kind, to.x, to.y, to.z));
    }

    static void clear(ServerLevel level, UUID caster) {
        run(level, "kill @e[type=minecraft:item_display,tag=" + tag(caster) + "]");
    }
}
