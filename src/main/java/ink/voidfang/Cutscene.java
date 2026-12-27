package ink.voidfang;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/** Client clock and camera path. */
public final class Cutscene {
    public record Shot(Vec3 pos, float yaw, float pitch) {}

    private static int age = -1;
    private static Vec3 targetPos = Vec3.ZERO;
    private static int targetId;
    private static CameraType previous;

    public static boolean active() { return age >= 0; }
    public static float time(float partial) { return age + partial; }

    static void start(Minecraft mc, int id) {
        if (mc.level == null || mc.player == null) return;
        Entity target = mc.level.getEntity(id);
        targetId = id;
        targetPos = target != null ? target.position() : mc.player.position();
        previous = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);   // so your own character is visible
        age = 0;
    }

    static void tick(Minecraft mc) {
        if (age < 0 || mc.isPaused()) return;
        Entity target = mc.level == null ? null : mc.level.getEntity(targetId);
        if (target != null && target.isAlive()) targetPos = target.position();
        if (++age >= Ultimate.LENGTH || mc.player == null || !mc.player.isAlive()) {
            age = -1;
            if (previous != null) mc.options.setCameraType(previous);
        }
    }

    public static Shot shot(float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (!active() || mc.player == null || mc.level == null) return null;
        float t = time(partial);
        Vec3 me = mc.player.getPosition(partial).add(0, 1.3, 0);
        Vec3 foe = targetPos.add(0, 1, 0);
        Vec3 flat = new Vec3(foe.x - me.x, 0, foe.z - me.z).normalize();
        double facing = Math.atan2(flat.z, flat.x);
        Vec3 look, pos;
        if (t < 40) {            // slow hero orbit, pushing in
            pos = orbit(me, facing - 0.9 + t * 0.025, 4.5 - t * 0.05, 0.2);
            look = me;
        } else if (t < 70) {     // fast low-angle whip around
            pos = orbit(me, facing + 0.1 + ease((t - 40) / 30f) * Math.PI * 2, 3.0, -0.8);
            look = me.add(0, 0.3, 0);
        } else if (t < 122) {    // hard cuts around the target, one per slash
            int cut = (int) ((t - 70) / 8);
            pos = orbit(foe, facing + cut * 2.4 + (t % 8) * 0.03, 5.5 - (t % 8) * 0.12, cut % 2 == 0 ? 2.0 : -0.4);
            look = foe;
        } else if (t < 150) {    // calm before the blast
            pos = orbit(foe, facing + 0.5, 16 - (t - 122) * 0.1, 0.5);   // low wide shot of the giant blade
            look = foe.add(0, 7 - (t > 144 ? (t - 144) : 0), 0);
        } else {                 // pull far back with a decaying shake
            double shake = Math.max(0, 1 - (t - 150) / 25.0) * 0.6;
            pos = orbit(foe, facing + Math.PI - 0.6, 8 + ease((t - 150) / 30f) * 8, 4)
                    .add(Math.sin(t * 9.1) * shake, Math.sin(t * 11.7) * shake, Math.cos(t * 8.3) * shake);
            look = foe;
        }
        // Keep the camera out of walls.
        Vec3 hit = mc.level.clip(new ClipContext(look, pos, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)).getLocation();
        pos = hit.add(look.subtract(hit).normalize().scale(0.2));
        Vec3 d = look.subtract(pos);
        float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90f;
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        return new Shot(pos, yaw, pitch);
    }

    private static Vec3 orbit(Vec3 centre, double angle, double radius, double height) {
        return centre.add(-Math.cos(angle) * radius, height, -Math.sin(angle) * radius);
    }

    private static double ease(float x) {
        float c = Math.max(0, Math.min(1, x));
        return c * c * (3 - 2 * c);
    }
}
