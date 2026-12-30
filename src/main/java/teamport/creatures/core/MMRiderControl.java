package teamport.creatures.core;

import net.minecraft.core.entity.Mob;
import net.minecraft.core.util.helper.MathHelper;
import org.joml.primitives.AABBd;
import org.joml.primitives.AABBdc;

public final class MMRiderControl {
	private static final double MAX_HORIZONTAL_STEP = 1.0;
	private static final double MAX_VERTICAL_STEP = 2.0;
	private static final double GROUND_PROBE = 0.05;

	private double targetX;
	private double targetY;
	private double targetZ;
	private boolean pending;
	private boolean driven;

	public void accept(Mob mount, double x, double y, double z, float yaw) {

		if (pending && !mount.world.isClientSide) {
			apply(mount);
		}
		mount.yRot = yaw;
		mount.yBodyRot = yaw;
		targetX = x;
		targetY = y;
		targetZ = z;
		pending = true;
		driven = true;
	}

	public void forget() {
		pending = false;
		driven = false;
	}

	public boolean apply(Mob mount) {
		if (!driven) {
			return false;
		}
		if (!pending) {

			mount.xd = mount.yd = mount.zd = 0.0;
			return true;
		}
		pending = false;

		double footY = mount.bb.minY + mount.heightOffset;

		mount.move(
			clamp(targetX - mount.x, MAX_HORIZONTAL_STEP),
			clamp(targetY - footY, MAX_VERTICAL_STEP),
			clamp(targetZ - mount.z, MAX_HORIZONTAL_STEP));
		land(mount);

		mount.xd = 0.0;
		mount.yd = 0.0;
		mount.zd = 0.0;
		return true;
	}

	private static void land(Mob mount) {
		if (mount.onGround) {
			return;
		}
		double gap = -GROUND_PROBE;
		for (AABBdc cube : mount.world.getCubes(mount, MathHelper.aabbExpand(mount.bb, 0.0, gap, 0.0, new AABBd()))) {
			gap = MathHelper.aabbClipYCollide(cube, mount.bb, gap);
		}
		if (gap > -GROUND_PROBE) {
			mount.move(0.0, -GROUND_PROBE, 0.0);
		}
	}

	private static double clamp(double delta, double limit) {
		return Math.max(-limit, Math.min(limit, delta));
	}
}
