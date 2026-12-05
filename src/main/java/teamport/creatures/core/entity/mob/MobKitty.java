package teamport.creatures.core.entity.mob;

import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.EntityItem;
import net.minecraft.core.entity.animal.MobAnimal;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.util.helper.MathHelper;
import net.minecraft.core.util.helper.UUIDHelper;
import net.minecraft.core.world.World;
import org.jetbrains.annotations.NotNull;
import teamport.creatures.core.MMUtils;
import teamport.creatures.core.block.LitterboxEntity;
import teamport.creatures.core.item.MMItems;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class MobKitty extends MobAnimal {
	public static final int MASK_TAMED = 0b0000_0001;
	public static final int MASK_SITTING = 0b0000_0010;
	public static final int DATA_GENERIC_FLAGS = 16;
	public static final int DATA_OWNER_UUID = 17;

	public static final int DATA_SKIN = 18;

	private static final byte EVENT_SMOKE = 6;
	private static final byte EVENT_HEARTS = 7;

	private int potty;
	private int usingPottyTime = 0;
	private int boredom;
	private final float soundPitch = (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F;

	public MobKitty(World world) {
		super(world);

		setSize(0.7F, 0.5F);

		heartsHalvesLife = 10;
		setSkin(random.nextInt(4));
		boredom = random.nextInt(400) + 800;
		potty = random.nextInt(6000) + 6000;
	}

	@Override
	protected void defineSynchedData() {
		super.defineSynchedData();
		entityData.define(DATA_GENERIC_FLAGS, (byte) 0, Byte.class);
		entityData.define(DATA_OWNER_UUID, null, UUID.class);
		entityData.define(DATA_SKIN, (byte) 0, Byte.class);
	}

	public boolean isTamed() {
		return (entityData.getByte(DATA_GENERIC_FLAGS) & MASK_TAMED) != 0;
	}

	public void setTamed(boolean flag) {
		byte data = entityData.getByte(DATA_GENERIC_FLAGS);
		entityData.set(DATA_GENERIC_FLAGS, flag ? (byte) (data | MASK_TAMED) : (byte) (data & ~MASK_TAMED));
	}

	public boolean isSitting() {
		return (entityData.getByte(DATA_GENERIC_FLAGS) & MASK_SITTING) != 0;
	}

	public void setSitting(boolean flag) {
		byte data = entityData.getByte(DATA_GENERIC_FLAGS);
		entityData.set(DATA_GENERIC_FLAGS, flag ? (byte) (data | MASK_SITTING) : (byte) (data & ~MASK_SITTING));
	}

	public UUID getKittyOwner() {
		return entityData.getUUID(DATA_OWNER_UUID);
	}

	public void setKittyOwner(UUID uuid) {
		entityData.set(DATA_OWNER_UUID, uuid);
	}

	public int getSkin() {
		int skin = entityData.getByte(DATA_SKIN);
		return skin < 0 || skin > 3 ? 0 : skin;
	}

	public void setSkin(int skin) {
		entityData.set(DATA_SKIN, (byte) skin);
	}

	@Override
	public void handleEntityEvent(byte event, float value) {
		if (event == EVENT_HEARTS) {
			showHeartsOrSmokeFX(true);
		} else if (event == EVENT_SMOKE) {
			showHeartsOrSmokeFX(false);
		} else {
			super.handleEntityEvent(event, value);
		}
	}

	@Override
	public int getMaxHealth() {
		return 15;
	}

	@Override
	public String getEntityTexture() {
		return isTamed() ? "/assets/creatures/textures/entity/kitty/tamed_" + getSkin() + ".png" : "/assets/creatures/textures/entity/kitty/" + getSkin() + ".png";
	}

	@Override
	public String getDefaultEntityTexture() {
		return isTamed() ? "/assets/creatures/textures/entity/kitty/tamed_0.png" : "/assets/creatures/textures/entity/kitty/0.png";
	}

	void showHeartsOrSmokeFX(boolean hearts) {
		String particle = "heart";
		if (!hearts) {
			particle = "smoke";
		}

		for (int i = 0; i < 7; i++) {
			double motionX = random.nextGaussian() * 0.02;
			double motionY = random.nextGaussian() * 0.02;
			double motionZ = random.nextGaussian() * 0.02;
			world
				.spawnParticle(
					particle,
					x + (double) (random.nextFloat() * bbWidth * 2.0F) - (double) bbWidth,
					y + 0.5 + (double) (random.nextFloat() * bbHeight),
					z + (double) (random.nextFloat() * bbWidth * 2.0F) - (double) bbWidth,
					motionX,
					motionY,
					motionZ,
					0,
					false
				);
		}
	}

	@Override
	public boolean interact(@NotNull Player player) {
		if (!world.isClientSide) {
			ItemStack heldItem = player.getHeldItem();

			if (heldItem != null && isFeed(heldItem)) {
				if (!isTamed()) {
					world.playSoundEffect(player,
						SoundCategory.ENTITY_SOUNDS,
						x,
						y,
						z,
						"creatures:mob.kitty.eating",
						1.0F,
						soundPitch);

					lookAt(player, 30.0F, 30.0F);
					MMUtils.consumeHeld(player, heldItem);

					if (random.nextInt(3) == 0) {
						setTamed(true);
						setKittyOwner(player.uuid);
						world.sendTrackedEntityStatusUpdatePacket(this, EVENT_HEARTS);
					} else {
						world.sendTrackedEntityStatusUpdatePacket(this, EVENT_SMOKE);
					}
				} else {
					heal(2);
					MMUtils.consumeHeld(player, heldItem);
				}
			}

			if (isTamed() && Objects.equals(player.uuid, getKittyOwner()) && player.getHeldItem() == null) {
				setSitting(!isSitting());
			}
		}

		return true;
	}

	private static boolean isFeed(@NotNull ItemStack stack) {
		return stack.itemID == Items.FOOD_FISH_RAW.id || stack.itemID == MMItems.PET_FOOD.id;
	}

	public float getTailRotation() {
		return isTamed() ? (0.55F - (float) (getMaxHealth() - getHealth()) * 0.2F) * (float) Math.PI : (float) (Math.PI / 5);
	}

	@Override
	protected boolean canDespawn() {
		return !isTamed() && super.canDespawn();
	}

	@Override
	protected String getDeathSound() {
		return "creatures:mob.kitty.death";
	}

	@Override
	protected String getHurtSound() {
		return "creatures:mob.kitty.hurt";
	}

	@Override
	public String getLivingSound() {
		return isTamed() && random.nextInt(3) == 0 ? "creatures:mob.kitty.purr" : "creatures:mob.kitty";
	}

	@Override
	protected void attackEntity(@NotNull Entity entity, float distance) {
		if (!(entity instanceof EntityItem)) {
			if (!(distance > 2.0F) || !(distance < 6.0F) || this.random.nextInt(10) != 0) {
				if ((double) distance < 1.5 && entity.bb.maxY > this.bb.minY && entity.bb.minY < this.bb.maxY) {
					attackTime = 20;
					entity.hurt(this, 2, DamageType.COMBAT);
				}
			} else if (this.onGround) {
				double d = entity.x - this.x;
				double d1 = entity.z - this.z;
				float f1 = MathHelper.sqrt(d * d + d1 * d1);
				this.xd = d / (double) f1 * 0.5 * 0.8F + this.xd * 0.2F;
				this.zd = d1 / (double) f1 * 0.5 * 0.8F + this.zd * 0.2F;
				this.yd = 0.4F;
			}
		}
	}

	@Override
	protected void updateAI() {
		super.updateAI();

		if (target == null && boredom-- <= 0) {
			List<EntityItem> nearbyEntities = world.getEntitiesWithinAABB(EntityItem.class, MMUtils.grow(bb, 16.0, 4.0, 16.0));

			if (!nearbyEntities.isEmpty()) {
				for (EntityItem entityItem : nearbyEntities) {
					if (entityItem.item != null && entityItem.item.itemID == Items.STRING.id) {
						setTarget(entityItem);
					}
				}
			}
		}

		if (boredom-- <= -400) {
			boredom = random.nextInt(400) + 800;
		}

		if (getTarget() instanceof EntityItem) {
			if (MMUtils.grow(bb, 0.5, 2.0, 0.5).intersectsAABB(getTarget().bb)) {
				getTarget().move(xd * (random.nextInt(3) + 1), yd + 0.1, zd * (random.nextInt(3) + 1));
			}
		}

		if (target == null && boredom-- <= 0) {
			List<MobBird> nearbyBirds = world.getEntitiesWithinAABB(MobBird.class, MMUtils.grow(bb, 16.0, 4.0, 16.0));

			if (!nearbyBirds.isEmpty()) {
				setTarget(nearbyBirds.get(world.rand.nextInt(nearbyBirds.size())));
			}
		}

		if (isTamed()) {
			if (isSitting()) {
				moveForward = 0.0f;
				moveStrafing = 0.0f;
				isJumping = false;
			}

			if (potty-- <= 0) {
				List<TileEntity> tileEntities = world.getLoadedTileEntityList();

				if (!tileEntities.isEmpty()) {
					for (TileEntity tileEntity : tileEntities) {
						if (tileEntity instanceof LitterboxEntity) {
							LitterboxEntity litterbox = (LitterboxEntity) tileEntity;

							if (!litterbox.isFilthy && potty <= 0) {
								pathToEntity = world.getEntityPathToXYZ(this, litterbox.tilePos.x, litterbox.tilePos.y, litterbox.tilePos.z, 16.0F);
								if (distanceToSqr(litterbox.tilePos.x, litterbox.tilePos.y, litterbox.tilePos.z) < 4.0 && !isPassenger()) {
									setPos(litterbox.tilePos.x, litterbox.tilePos.y, litterbox.tilePos.z);
									startRiding(litterbox);
								}
							}

							if (isPassenger() && usingPottyTime-- <= -200) {
								litterbox.ejectRider();
								litterbox.isFilthy = true;
								usingPottyTime = 0;
								potty = random.nextInt(6000) + 6000;
							}
						}
					}
				}
			}
		}

		Player player = world.getClosestPlayerToEntity(this, 16.0);
		if (player != null && player.distanceToSqr(x, y, z) > 4.0) {
			ItemStack heldStack = player.getCurrentEquippedItem();
			if (heldStack != null && !isSitting() && isFeed(heldStack)) {
				lookAt(player, 30.0F, 30.0F);
				moveForward = 1.0F;

				if (player.distanceToSqr(this) <= 12.0)
					moveForward = 0.0F;
			}
		}
	}

	@Override
	public void addAdditionalSaveData(@NotNull CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putBoolean("IsTamed", isTamed());
		tag.putBoolean("IsSitting", isSitting());
		tag.putInt("Skin", getSkin());

		UUIDHelper.writeToTag(tag, getKittyOwner(), "OwnerUUID");
	}

	@Override
	public void readAdditionalSaveData(@NotNull CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		setTamed(tag.getBoolean("IsTamed"));
		setSitting(tag.getBoolean("IsSitting"));
		setSkin(tag.getInteger("Skin"));

		UUID ownerUUID = UUIDHelper.readFromTag(tag, "OwnerUUID");
		if (ownerUUID != null) {
			setKittyOwner(ownerUUID);
		} else {
			String legacyName = tag.getString("Owner");
			if (!legacyName.isEmpty()) {
				UUIDHelper.runConversionAction(legacyName, this::setKittyOwner, null);
			}
		}
	}
}
