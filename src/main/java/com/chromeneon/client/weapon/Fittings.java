package com.chromeneon.client.weapon;

import com.chromeneon.client.body.BodyMesh;
import com.chromeneon.weapon.Attachment;
import com.chromeneon.weapon.Build;
import com.chromeneon.weapon.Gun;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.joml.Vector3f;

/** Where attachments sit on every gun, and drawing them there. Places are in the numbers of the gun's model: x to the right, y up, z towards you. */
public final class Fittings {
    /** What is not there is where nothing fits. */
    private record Spots(Vector3f sight, Vector3f muzzle, Vector3f below, Vector3f chamber) {}

    private static final Spots PISTOL = new Spots(new Vector3f(8, 11.7F, 8.6F), new Vector3f(8, 10.36F, 1.3F), new Vector3f(8, 7.0F, 4.4F), new Vector3f(9.0F, 9.0F, 12.0F)),
            SHOTGUN = new Spots(new Vector3f(8, 11.8F, 11.4F), new Vector3f(8, 10.5F, -5.2F), new Vector3f(8, 8.1F, -2.6F), new Vector3f(9.25F, 8.6F, 11.4F)),
            SMART_RIFLE = new Spots(new Vector3f(8, 11.6F, 10), new Vector3f(8, 9.86F, -8.0F), new Vector3f(8, 8.35F, 1.2F), new Vector3f(9.2F, 8.8F, 13.0F)),
            SMG = new Spots(new Vector3f(8, 11.65F, 7.2F), new Vector3f(8, 9.75F, -4.0F), new Vector3f(8, 8.45F, -0.7F), new Vector3f(9.15F, 9.8F, 5.2F)),
            REVOLVER = new Spots(new Vector3f(8, 11.95F, 6.4F), new Vector3f(8, 10.4F, -4.9F), new Vector3f(8, 8.05F, 1.2F), new Vector3f(8.95F, 8.7F, 11.4F)),
            SNIPER = new Spots(new Vector3f(8, 11.4F, 9), new Vector3f(8, 9.9F, -16.8F), new Vector3f(8, 7.7F, 1.4F), new Vector3f(9.15F, 8.5F, 12.0F));

    private Fittings() {}

    private static Spots of(Gun gun) {
        return switch (gun) {
            case PISTOL -> PISTOL;
            case SHOTGUN -> SHOTGUN;
            case SMART_RIFLE -> SMART_RIFLE;
            case SMG -> SMG;
            case REVOLVER -> REVOLVER;
            case SNIPER -> SNIPER;
        };
    }

    /** Where this attachment goes, or null if it is inside the gun. */
    public static Vector3f spot(Gun gun, Attachment.Place place) {
        Spots spots = of(gun);
        return switch (place) {
            case SIGHT -> spots.sight;
            case MUZZLE -> spots.muzzle;
            case BELOW -> spots.below;
            case CHAMBER -> spots.chamber;
            case MAGAZINE -> null;
        };
    }

    /** The front end of the barrel, with whatever is on it. */
    static Vector3f muzzle(Build build) {
        Vector3f end = new Vector3f(Moves.of(build.gun()).muzzle()), on = spot(build.gun(), Attachment.Place.MUZZLE);
        if (build.has(Attachment.SILENCER)) end.z = on.z - 7.5F;
        else if (build.has(Attachment.MUZZLE_BRAKE)) end.z = on.z - 3.7F;
        else if (build.has(Attachment.LONG_BARREL)) end.z = on.z - 8.5F;
        return end;
    }

    /** The height you look along when you aim. */
    static float sight(Build build) {
        return build.has(Attachment.RED_DOT) || build.has(Attachment.LONG_SCOPE) ? spot(build.gun(), Attachment.Place.SIGHT).y + 2.1F : Moves.of(build.gun()).sight();
    }

    /** How long a magazine looks. */
    public static float length(List<Attachment> parts) { return parts.contains(Attachment.BIG_MAGAZINE) ? 1.35F : 1; }

    /** Draws everything fitted to a gun. The drawing position is at the middle of the gun's model (8, 8, 8), with y up. back: how far a pistol's slide has jumped. */
    public static void draw(PoseStack pose, SubmitNodeCollector out, int light, int overlay, Gun gun, List<Attachment> parts, float back) {
        for (Attachment part : parts) {
            Vector3f at = spot(gun, part.place);
            if (at == null) continue;
            pose.pushPose();
            pose.translate((at.x - 8) / 16, (at.y - 8) / 16, (at.z - 8 + (part.place == Attachment.Place.SIGHT && gun == Gun.PISTOL ? back : 0)) / 16);
            if (part.place == Attachment.Place.CHAMBER) { // lying along the side
                pose.scale(0.24F, 0.24F, 0.24F);
                pose.rotateDegrees(Axis.XP, 90);
            }
            pose.scale(-1, -1, 1);
            BodyMesh.get("item/" + part.id()).draw(pose, out, light, overlay, "item/" + part.id(), (name, p) -> {});
            pose.popPose();
        }
    }
}
