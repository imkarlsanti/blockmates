package com.blockmates.entity.blockmate;

import com.blockmates.Blockmates;
import com.blockmates.client.renderer.entity.state.WeaponKind;
import com.blockmates.inventory.BlockmateActionMenu;
import com.blockmates.inventory.BlockmateMenu;
import com.blockmates.item.BlockmateItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Containers;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class BlockmateEntity extends TamableAnimal implements MenuProvider, RangedAttackMob {

	private static final EntityDataAccessor<String> BLOCKMATE_TYPE = SynchedEntityData.defineId(BlockmateEntity.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<Integer> LEVEL = SynchedEntityData.defineId(BlockmateEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> XP = SynchedEntityData.defineId(BlockmateEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> TASK_MODE = SynchedEntityData.defineId(BlockmateEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> OXIDATION_LEVEL = SynchedEntityData.defineId(BlockmateEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> IS_WAXED = SynchedEntityData.defineId(BlockmateEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> HAS_CHEST = SynchedEntityData.defineId(BlockmateEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> IS_LIT = SynchedEntityData.defineId(BlockmateEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<String> FLOWER_HEAD = SynchedEntityData.defineId(BlockmateEntity.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<Integer> CARRY_SLOT = SynchedEntityData.defineId(BlockmateEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> CARRY_FLIGHT = SynchedEntityData.defineId(BlockmateEntity.class, EntityDataSerializers.INT);

	/** Dónde va cargado (getCarrySlot) y cómo está volando quien lo carga (getCarryFlight). */
	public static final int CARRY_NONE = 0, CARRY_HEAD = 1, CARRY_RIGHT_SHOULDER = 2, CARRY_LEFT_SHOULDER = 3;
	public static final int FLIGHT_NONE = 0, FLIGHT_ELYTRA = 1, FLIGHT_CREATIVE = 2;

	private final SimpleContainer inventory = new SimpleContainer(11);
	@Nullable
	public BlockPos guardCenterPos = null;
	@Nullable
	private BlockPos previousLightPos = null;
	private int previousLightLevel = 0;
	public int shieldDisabledTicks = 0;
	private boolean ownerWasSneaking = false;

	/** Eventos de entidad que el servidor envía para disparar reacciones animadas en el cliente. */
	public static final byte EVENT_HAPPY = 60;
	public static final byte EVENT_CELEBRATE = 61;
	public static final byte EVENT_BLOCK = 62;
	public int blockTicks = 0;
	/** Horno del Blockmate de piedra. */
	private final BlockmateFurnace furnace = new BlockmateFurnace(this);
	/** Ticks restantes de la animación de alegría / celebración (solo se usan en el cliente). */
	public int happyTicks = 0;
	/** Muelles de la animación procedural (solo se actualizan en el cliente). */
	public final ProceduralMotion motion = new ProceduralMotion();
	public int celebrateTicks = 0;

	public enum Mode {
		SIT("blockmates.mode.sit"),
		FOLLOW("blockmates.mode.follow"),
		GUARD("blockmates.mode.guard"),
		WANDER("blockmates.mode.wander");

		private final String translationKey;

		Mode(String translationKey) {
			this.translationKey = translationKey;
		}

		public String getTranslationKey() {
			return translationKey;
		}

		public Component getDisplayName() {
			return Component.translatable(translationKey);
		}

		public static Mode fromId(int id) {
			Mode[] values = values();
			if (id < 0 || id >= values.length) {
				return FOLLOW;
			}
			return values[id];
		}
	}

	public BlockmateEntity(EntityType<? extends BlockmateEntity> entityType, Level level) {
		super(entityType, level);
		// El equipamiento ya se guarda/suelta a través del inventario propio, así que no debe soltarse dos veces.
		this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
		this.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
	}

	@Override
	public boolean canAttack(LivingEntity target) {
		return !this.isOwnedBy(target) && super.canAttack(target);
	}

	/**
	 * Guarda el objeto en la mochila (ranuras 2-10) y devuelve lo que no cupo.
	 */
	public ItemStack addToBackpack(ItemStack stack) {
		ItemStack remaining = stack.copy();
		for (int pass = 0; pass < 2 && !remaining.isEmpty(); pass++) {
			for (int slot = 2; slot < this.inventory.getContainerSize() && !remaining.isEmpty(); slot++) {
				ItemStack existing = this.inventory.getItem(slot);
				if (pass == 0 && !existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, remaining)) {
					int moved = Math.min(remaining.getCount(), existing.getMaxStackSize() - existing.getCount());
					if (moved > 0) {
						existing.grow(moved);
						remaining.shrink(moved);
					}
				} else if (pass == 1 && existing.isEmpty()) {
					this.inventory.setItem(slot, remaining.split(Math.min(remaining.getCount(), remaining.getMaxStackSize())));
				}
			}
		}
		return remaining;
	}

	public static AttributeSupplier.Builder createBlockmateAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 10.0D)
				.add(Attributes.MOVEMENT_SPEED, 0.28D)
				.add(Attributes.ATTACK_DAMAGE, 2.0D)
				.add(Attributes.ARMOR, 0.0D)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.0D)
				.add(Attributes.FOLLOW_RANGE, 32.0D)
				.add(Attributes.SCALE, 1.0D);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(BLOCKMATE_TYPE, BlockmateType.GRASS.getName());
		builder.define(LEVEL, 1);
		builder.define(XP, 0);
		builder.define(TASK_MODE, Mode.FOLLOW.ordinal());
		builder.define(OXIDATION_LEVEL, 0);
		builder.define(IS_WAXED, false);
		builder.define(HAS_CHEST, false);
		builder.define(IS_LIT, false);
		builder.define(FLOWER_HEAD, "");
		builder.define(CARRY_SLOT, CARRY_NONE);
		builder.define(CARRY_FLIGHT, FLIGHT_NONE);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(1, new FloatGoal(this));
		this.goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
		this.goalSelector.addGoal(3, new BlockmateRangedAttackGoal(this, 1.0D, 20, 15.0F));
		this.goalSelector.addGoal(4, new BlockmateMeleeAttackGoal(this, 1.0D, true));
		// Igual que el lobo: empieza a seguir a 10 bloques, se detiene a 2 y se teletransporta al dueño si se aleja >12
		this.goalSelector.addGoal(5, new BlockmateFollowOwnerGoal(this, 1.0D, 10.0F, 2.0F));
		this.goalSelector.addGoal(6, new BlockmateGuardGoal(this, 1.0D));
		// Trabajo según la herramienta equipada (pico, hacha, azada, pala); ver BlockmateWorkGoal
		this.goalSelector.addGoal(6, new BlockmateWorkGoal(this));
		WaterAvoidingRandomStrollGoal stroll = new WaterAvoidingRandomStrollGoal(this, 0.6D);
		stroll.setInterval(300);
		this.goalSelector.addGoal(8, stroll);
		this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8.0F));
		this.goalSelector.addGoal(10, new RandomLookAroundGoal(this));

		this.targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
		this.targetSelector.addGoal(3, new HurtByTargetGoal(this).setAlertOthers());
		// Solo en modo Guardia ataca monstruos por iniciativa propia, y únicamente los que se acercan a su puesto
		this.targetSelector.addGoal(4, new BlockmateGuardTargetGoal(this));
	}

	public void dropItem(ItemStack stack) {
		if (!stack.isEmpty() && this.level() instanceof ServerLevel sl) {
			this.spawnAtLocation(sl, stack);
		}
	}

	@Override
	public boolean isFood(ItemStack stack) {
		return this.getBlockmateType().isFood(stack);
	}

	/**
	 * Un jugador no puede ser vehículo en vanilla (su tipo no es serializable), así que "subirse a la cabeza"
	 * se implementa siguiendo la posición de la cabeza del dueño en lugar de usar startRiding.
	 */
	/** El diamante gasta la mitad de durabilidad en herramientas y escudo. */
	public boolean sparesDurability() {
		return getBlockmateType() == BlockmateType.DIAMOND && this.getRandom().nextBoolean();
	}

	public boolean isMountedOnOwner() {
		return getCarrySlot() != CARRY_NONE;
	}

	public int getCarrySlot() {
		return this.entityData.get(CARRY_SLOT);
	}

	public int getCarryFlight() {
		return this.entityData.get(CARRY_FLIGHT);
	}

	private boolean isSlotTaken(Player owner, int slot) {
		return !this.level().getEntitiesOfClass(BlockmateEntity.class, owner.getBoundingBox().inflate(2.0D),
				other -> other != this && other.getCarrySlot() == slot && other.isOwnedBy(owner)).isEmpty();
	}

	/**
	 * Sube al Blockmate a la cabeza o a un hombro libre (primero el derecho). Devuelve false si no hay sitio.
	 */
	public boolean mountOnOwner(Player owner, boolean shoulder) {
		if (!this.isOwnedBy(owner) || this.isFrozenStatue()) {
			return false;
		}
		int slot;
		if (!shoulder) {
			slot = isSlotTaken(owner, CARRY_HEAD) ? CARRY_NONE : CARRY_HEAD;
		} else if (!isSlotTaken(owner, CARRY_RIGHT_SHOULDER)) {
			slot = CARRY_RIGHT_SHOULDER;
		} else {
			slot = isSlotTaken(owner, CARRY_LEFT_SHOULDER) ? CARRY_NONE : CARRY_LEFT_SHOULDER;
		}
		if (slot == CARRY_NONE) {
			return false;
		}
		this.entityData.set(CARRY_SLOT, slot);
		this.ownerWasSneaking = owner.isShiftKeyDown();
		this.getNavigation().stop();
		this.setNoGravity(true);
		return true;
	}

	public void dismountFromOwner() {
		this.entityData.set(CARRY_SLOT, CARRY_NONE);
		this.entityData.set(CARRY_FLIGHT, FLIGHT_NONE);
		this.setNoGravity(false);
		this.noPhysics = false;
	}

	private void tickMountedOnOwner() {
		LivingEntity owner = this.getOwner();
		if (!(owner instanceof Player player) || !owner.isAlive() || owner.level() != this.level()) {
			dismountFromOwner();
			return;
		}
		boolean sneaking = player.isShiftKeyDown();
		if (sneaking && !this.ownerWasSneaking) {
			dismountFromOwner();
			this.snapTo(player.getX(), player.getY(), player.getZ(), this.getYRot(), this.getXRot());
			return;
		}
		this.ownerWasSneaking = sneaking;

		this.noPhysics = true;
		this.getNavigation().stop();
		this.fallDistance = 0.0D;
		this.setDeltaMovement(Vec3.ZERO);
		// El vuelo se calcula en el servidor porque el cliente no conoce el vuelo creativo de otros jugadores
		this.entityData.set(CARRY_FLIGHT, player.isFallFlying() ? FLIGHT_ELYTRA : (player.getAbilities().flying ? FLIGHT_CREATIVE : FLIGHT_NONE));

		int slot = getCarrySlot();
		if (slot == CARRY_HEAD) {
			this.snapTo(player.getX(), player.getY() + player.getBbHeight() - 0.05D, player.getZ(), player.getYRot(), 0.0F);
		} else {
			float yaw = player.yBodyRot * ((float) Math.PI / 180.0F);
			double side = slot == CARRY_RIGHT_SHOULDER ? 0.35D : -0.35D;
			this.snapTo(player.getX() - Math.cos(yaw) * side, player.getY() + player.getBbHeight() - 0.45D,
					player.getZ() - Math.sin(yaw) * side, player.getYRot(), 0.0F);
		}
		this.setYHeadRot(player.getYRot());
	}

	@Override
	public void handleEntityEvent(byte id) {
		if (id == EVENT_HAPPY) {
			this.happyTicks = 40;
		} else if (id == EVENT_BLOCK) {
			this.blockTicks = 10;
		} else if (id == EVENT_CELEBRATE) {
			this.celebrateTicks = 36;
			this.happyTicks = 40;
		} else {
			super.handleEntityEvent(id);
		}
	}

	@Override
	public boolean isNoAi() {
		return super.isNoAi() || this.isMountedOnOwner();
	}

	/**
	 * Cada arma/herramienta tiene su propia duración y tipo de golpe (los más pesados son más lentos; lanza y tridente pinchan).
	 */
	@Override
	public boolean swing(InteractionHand hand, SwingAnimation animation, boolean sendToSelf) {
		WeaponKind kind = WeaponKind.of(this.getMainHandItem());
		SwingAnimationType type = kind == WeaponKind.SPEAR || kind == WeaponKind.TRIDENT ? SwingAnimationType.STAB : SwingAnimationType.WHACK;
		return super.swing(hand, new SwingAnimation(type, kind.swingDuration()), sendToSelf);
	}

	@Override
	public boolean isPickable() {
		return !this.isMountedOnOwner() && super.isPickable();
	}

	@Override
	public boolean isPushable() {
		return !this.isMountedOnOwner() && super.isPushable();
	}

	public BlockmateFurnace getFurnace() {
		return furnace;
	}

	public SimpleContainer getInventory() {
		return inventory;
	}

	public boolean hasChest() {
		return this.entityData.get(HAS_CHEST);
	}

	/**
	 * Si las 9 ranuras de mochila están disponibles: con cofre equipado, o siempre en el Blockmate de Slime (imán de botín).
	 */
	public boolean hasBackpack() {
		return hasChest() || getBlockmateType() == BlockmateType.SLIME;
	}

	public void setHasChest(boolean hasChest) {
		this.entityData.set(HAS_CHEST, hasChest);
	}

	public int getOxidationLevel() {
		return this.entityData.get(OXIDATION_LEVEL);
	}

	public void setOxidationLevel(int level) {
		this.entityData.set(OXIDATION_LEVEL, Math.max(0, Math.min(3, level)));
		this.refreshAttributes();
	}

	public boolean isWaxed() {
		return this.entityData.get(IS_WAXED);
	}

	public void setWaxed(boolean waxed) {
		this.entityData.set(IS_WAXED, waxed);
	}

	public boolean isLit() {
		return this.entityData.get(IS_LIT);
	}

	public void setLit(boolean lit) {
		this.entityData.set(IS_LIT, lit);
	}

	public boolean isFrozenStatue() {
		return getBlockmateType() == BlockmateType.COPPER && getOxidationLevel() >= 3;
	}

	public ItemStack getFlowerHead() {
		String idStr = this.entityData.get(FLOWER_HEAD);
		if (idStr == null || idStr.isEmpty()) {
			return ItemStack.EMPTY;
		}
		var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(idStr));
		return item != null && item != Items.AIR ? new ItemStack(item) : ItemStack.EMPTY;
	}

	public void setFlowerHead(ItemStack flower) {
		if (flower == null || flower.isEmpty()) {
			this.entityData.set(FLOWER_HEAD, "");
		} else {
			Identifier key = BuiltInRegistries.ITEM.getKey(flower.getItem());
			this.entityData.set(FLOWER_HEAD, key != null ? key.toString() : "");
		}
	}

	public boolean isHoldingRangedWeapon() {
		return this.getMainHandItem().is(Items.BOW) || this.getMainHandItem().is(Items.CROSSBOW);
	}

	@Override
	public void performRangedAttack(LivingEntity target, float distanceFactor) {
		Arrow arrow = new Arrow(this.level(), this, new ItemStack(Items.ARROW), this.getMainHandItem());
		double dX = target.getX() - this.getX();
		double dY = target.getY(0.3333333333333333D) - arrow.getY();
		double dZ = target.getZ() - this.getZ();
		double dist = Math.sqrt(dX * dX + dZ * dZ);
		arrow.shoot(dX, dY + dist * 0.20000000298023224D, dZ, 1.6F, 12.0F);
		this.playSound(SoundEvents.SKELETON_SHOOT, 1.0F, 1.2F / (this.getRandom().nextFloat() * 0.4F + 0.8F));
		this.level().addFreshEntity(arrow);
	}

	public void syncInventoryToEquipment() {
		this.setItemInHand(InteractionHand.MAIN_HAND, this.inventory.getItem(0));
		this.setItemInHand(InteractionHand.OFF_HAND, this.inventory.getItem(1));
	}

	public void syncEquipmentToInventory() {
		this.inventory.setItem(0, this.getMainHandItem().copy());
		this.inventory.setItem(1, this.getOffhandItem().copy());
	}

	public BlockmateType getBlockmateType() {
		return BlockmateType.fromName(this.entityData.get(BLOCKMATE_TYPE));
	}

	public void setBlockmateType(BlockmateType type) {
		this.entityData.set(BLOCKMATE_TYPE, type.getName());
		this.refreshAttributes();
	}

	public int getBlockmateLevel() {
		return this.entityData.get(LEVEL);
	}

	public void setBlockmateLevel(int level) {
		this.entityData.set(LEVEL, Math.max(1, level));
		this.refreshAttributes();
		this.refreshDimensions();
	}

	public int getXp() {
		return this.entityData.get(XP);
	}

	public void setXp(int xp) {
		this.entityData.set(XP, xp);
	}

	public int getXpForNextLevel() {
		return getBlockmateLevel() * 40;
	}

	public void addXp(int amount) {
		int currentXp = getXp() + amount;
		int nextLevelXp = getXpForNextLevel();
		if (currentXp >= nextLevelXp) {
			currentXp -= nextLevelXp;
			setBlockmateLevel(getBlockmateLevel() + 1);
			this.heal(this.getMaxHealth());
			if (this.level() instanceof ServerLevel serverLevel) {
				serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 0.5D, this.getZ(), 20, 0.4D, 0.4D, 0.4D, 0.1D);
			}
			this.level().playSound(null, this.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 1.0F, 1.2F);
			this.level().broadcastEntityEvent(this, EVENT_CELEBRATE);
		}
		setXp(currentXp);
	}

	public Mode getTaskMode() {
		return Mode.fromId(this.entityData.get(TASK_MODE));
	}

	public void setTaskMode(Mode mode) {
		this.entityData.set(TASK_MODE, mode.ordinal());
		this.setOrderedToSit(mode == Mode.SIT);
		if (mode == Mode.GUARD) {
			this.guardCenterPos = this.blockPosition();
		}
	}

	public void cycleTaskMode(Player player) {
		Mode nextMode = switch (getTaskMode()) {
			case SIT -> Mode.FOLLOW;
			case FOLLOW -> Mode.GUARD;
			case GUARD -> Mode.WANDER;
			case WANDER -> Mode.SIT;
		};
		chooseTaskMode(nextMode, player);
	}

	/**
	 * Fija un modo concreto (botones del inventario) avisando al jugador.
	 */
	public void chooseTaskMode(Mode mode, Player player) {
		setTaskMode(mode);
		player.sendOverlayMessage(Component.translatable("blockmates.msg.mode", mode.getDisplayName()));
		this.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.8F, 1.2F);
	}

	public void packToItem(Player player) {
		ItemStack packed = BlockmateItem.createFromBlockmate(this, false);
		if (!player.getInventory().add(packed)) {
			this.dropItem(packed);
		}
		if (this.level() instanceof ServerLevel sl) {
			sl.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 0.5D, this.getZ(), 15, 0.3D, 0.3D, 0.3D, 0.05D);
		}
		this.playSound(SoundEvents.ITEM_PICKUP, 1.0F, 1.0F);
		this.discard();
	}

	public void refreshAttributes() {
		BlockmateType type = getBlockmateType();
		int level = getBlockmateLevel();

		float baseHp = type.getMaxHealth() + (level - 1) * 3.0F;
		float baseAtk = type.getAttackDamage() + (level - 1) * 0.75F;
		float baseArmor = type.getArmor() + (level - 1) * 0.5F;
		// Como un lobo domesticado: misma velocidad base (0,3) para todos los tipos, así siguen el ritmo de su dueño
		float speed = 0.3F;

		if (type == BlockmateType.COPPER) {
			int stage = getOxidationLevel();
			if (stage >= 3) {
				speed = 0.0F;
				baseArmor += 12.0F;
			} else {
				speed *= (1.0F - 0.10F * stage);
				baseArmor *= (1.0F + 0.15F * stage);
			}
		}

		var maxHealthAttr = this.getAttribute(Attributes.MAX_HEALTH);
		if (maxHealthAttr != null) {
			maxHealthAttr.setBaseValue(baseHp);
		}
		var attackAttr = this.getAttribute(Attributes.ATTACK_DAMAGE);
		if (attackAttr != null) {
			attackAttr.setBaseValue(baseAtk);
		}
		var armorAttr = this.getAttribute(Attributes.ARMOR);
		if (armorAttr != null) {
			armorAttr.setBaseValue(baseArmor);
		}
		var speedAttr = this.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speedAttr != null) {
			speedAttr.setBaseValue(speed);
		}
		var knockbackAttr = this.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
		if (knockbackAttr != null) {
			knockbackAttr.setBaseValue(isFrozenStatue() ? 1.0D : (type == BlockmateType.OBSIDIAN ? 0.8D : (type == BlockmateType.NETHERITE ? 0.7D : (type == BlockmateType.SLIME ? 0.6D : 0.0D))));
		}
		var scaleAttr = this.getAttribute(Attributes.SCALE);
		if (scaleAttr != null) {
			scaleAttr.setBaseValue(Math.min(1.5D, 0.65D + (level - 1) * 0.04D));
		}
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (LEVEL.equals(key)) {
			this.refreshDimensions();
		}
	}

	/**
	 * Nivel de luz que emite: Glowstone siempre 15; las maderas del Nether, según su llama (fuego normal / de almas).
	 */
	public int getEmittedLightLevel() {
		BlockmateType type = getBlockmateType();
		if (type == BlockmateType.GLOWSTONE) {
			return 15;
		}
		if (type.isNetherWood() && isLit()) {
			return type == BlockmateType.WARPED ? 10 : 14;
		}
		return 0;
	}

	@Override
	public boolean fireImmune() {
		// Solo la obsidiana y las maderas del Nether resisten el fuego; la netherita es duradera pero no inmune
		BlockmateType type = getBlockmateType();
		return type == BlockmateType.OBSIDIAN || type.isNetherWood() || super.fireImmune();
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
		BlockmateType type = getBlockmateType();

		// Off-hand Shield Blocking
		if (this.shieldDisabledTicks <= 0 && !this.getOffhandItem().isEmpty() && this.getOffhandItem().is(Items.SHIELD)) {
			if (!source.is(DamageTypeTags.BYPASSES_SHIELD) && !source.is(DamageTypeTags.IS_EXPLOSION)) {
				Entity direct = source.getDirectEntity();
				boolean blocked = true;
				if (direct != null) {
					Vec3 view = this.getViewVector(1.0F);
					Vec3 dir = direct.position().subtract(this.position()).normalize();
					blocked = dir.dot(view) > 0.0D;
				}
				if (blocked) {
					this.playSound(SoundEvents.SHIELD_BLOCK.value(), 1.0F, 0.8F + this.getRandom().nextFloat() * 0.4F);
					level.broadcastEntityEvent(this, EVENT_BLOCK);
					if (!sparesDurability()) {
						this.getOffhandItem().hurtAndBreak(Math.max(1, (int) amount), this, EquipmentSlot.OFFHAND);
					}
					this.syncEquipmentToInventory();

					// Axe attack disables shield for 5 seconds
					if (source.getEntity() instanceof LivingEntity attacker && attacker.getMainHandItem().is(ItemTags.AXES)) {
						this.shieldDisabledTicks = 100;
						this.playSound(SoundEvents.SHIELD_BREAK.value(), 0.8F, 0.8F);
					}
					return false;
				}
			}
		}

		// Obsidian: Collapse into dormant item instead of dying
		if (type == BlockmateType.OBSIDIAN && isTame() && amount >= this.getHealth() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			this.syncEquipmentToInventory();
			ItemStack collapsedStack = BlockmateItem.createFromBlockmate(this, true);
			this.dropItem(collapsedStack);

			level.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 0.5D, this.getZ(), 20, 0.4D, 0.4D, 0.4D, 0.1D);
			level.playSound(null, this.blockPosition(), SoundEvents.ANVIL_DESTROY, SoundSource.PLAYERS, 1.0F, 0.8F);

			LivingEntity owner = this.getOwner();
			if (owner instanceof Player player) {
				player.sendSystemMessage(Component.translatable("blockmates.msg.obsidian_collapsed"));
			}

			this.discard();
			return false;
		}

		boolean hurt = super.hurtServer(level, source, amount);
		// La obsidiana empuja a quien la golpea cuerpo a cuerpo
		if (hurt && type == BlockmateType.OBSIDIAN && source.getDirectEntity() instanceof LivingEntity attacker && !this.isOwnedBy(attacker)) {
			Vec3 away = attacker.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D).normalize();
			attacker.push(away.x * 0.7D, 0.3D, away.z * 0.7D);
		}
		return hurt;
	}

	@Override
	public void aiStep() {
		super.aiStep();

		if (this.level().isClientSide()) {
			this.motion.tick(this.getX() - this.xo, this.getY() - this.yo, this.getZ() - this.zo,
					this.yBodyRot, this.onGround() || this.isInWater() || this.isMountedOnOwner());
		}

		if (this.shieldDisabledTicks > 0) {
			this.shieldDisabledTicks--;
		}
		if (this.happyTicks > 0) {
			this.happyTicks--;
		}
		if (this.celebrateTicks > 0) {
			this.celebrateTicks--;
		}
		if (this.blockTicks > 0) {
			this.blockTicks--;
		}

		if (!this.level().isClientSide()) {
			if (isMountedOnOwner()) {
				tickMountedOnOwner();
			}
			if (getBlockmateType() == BlockmateType.STONE && this.level() instanceof ServerLevel serverLevel) {
				this.furnace.tick(serverLevel);
			}
			BlockmateType type = getBlockmateType();
			BlockPos pos = this.blockPosition();

			// Copper statue immobilize
			if (isFrozenStatue()) {
				this.getNavigation().stop();
				this.setDeltaMovement(Vec3.ZERO);
			}

			// Copper oxidation aging
			if (type == BlockmateType.COPPER && !isWaxed() && getOxidationLevel() < 3) {
				if (this.tickCount % 1200 == 0 && this.getRandom().nextFloat() < 0.20F) {
					setOxidationLevel(getOxidationLevel() + 1);
					this.playSound(SoundEvents.COPPER_PLACE, 0.6F, 1.1F);
					if (this.level() instanceof ServerLevel sl) {
						sl.sendParticles(ParticleTypes.SCRAPE, this.getX(), this.getY() + 0.5D, this.getZ(), 10, 0.3D, 0.3D, 0.3D, 0.05D);
					}
				}
			}

			// Slime magnet effect: pulls nearby floating item drops
			if (type == BlockmateType.SLIME && this.tickCount % 10 == 0) {
				List<ItemEntity> items = this.level().getEntitiesOfClass(ItemEntity.class, this.getBoundingBox().inflate(5.0D));
				for (ItemEntity item : items) {
					Vec3 motion = this.position().subtract(item.position()).normalize().scale(0.18D);
					item.setDeltaMovement(motion);
				}
			}

			// Backpack: stores nearby item drops (los Slime tienen almacenamiento propio, el resto necesita un cofre equipado)
			if (hasBackpack() && this.tickCount % 5 == 0) {
				for (ItemEntity item : this.level().getEntitiesOfClass(ItemEntity.class, this.getBoundingBox().inflate(1.0D))) {
					if (item.isRemoved() || item.hasPickUpDelay()) {
						continue;
					}
					ItemStack remaining = addToBackpack(item.getItem());
					if (remaining.getCount() != item.getItem().getCount()) {
						this.playSound(SoundEvents.ITEM_PICKUP, 0.2F, 1.4F);
					}
					if (remaining.isEmpty()) {
						item.discard();
					} else {
						item.setItem(remaining);
					}
				}
			}

			// Sculk radar: detects monsters behind walls
			if (type == BlockmateType.SCULK && this.tickCount % 40 == 0) {
				List<Monster> monsters = this.level().getEntitiesOfClass(Monster.class, this.getBoundingBox().inflate(16.0D));
				for (Monster m : monsters) {
					if (!m.hasEffect(MobEffects.GLOWING)) {
						m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, false, false));
						if (this.level() instanceof ServerLevel sl) {
							sl.sendParticles(ParticleTypes.SCULK_SOUL, this.getX(), this.getY() + 0.6D, this.getZ(), 4, 0.2D, 0.2D, 0.2D, 0.05D);
						}
						this.playSound(SoundEvents.SCULK_CLICKING, 0.7F, 1.4F);
						this.getLookControl().setLookAt(m, 30.0F, 30.0F);
						break;
					}
				}
			}

			// Nether woods fire management
			if (type.isNetherWood() && isLit()) {
				if (this.isInWaterOrRain()) {
					setLit(false);
					this.playSound(SoundEvents.FIRE_EXTINGUISH, 0.7F, 1.2F);
					if (this.level() instanceof ServerLevel sl) {
						sl.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + this.getBbHeight() + 0.1D, this.getZ(), 8, 0.1D, 0.1D, 0.1D, 0.02D);
					}
				} else if (this.level() instanceof ServerLevel sl) {
					if (type == BlockmateType.CRIMSON) {
						sl.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + this.getBbHeight() + 0.05D, this.getZ(), 1, 0.04D, 0.02D, 0.04D, 0.01D);
					} else if (type == BlockmateType.WARPED) {
						sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + this.getBbHeight() + 0.05D, this.getZ(), 1, 0.04D, 0.02D, 0.04D, 0.01D);
					}
				}
			}

			// Hojas y esporas correspondientes para TODAS las maderas
			if (this.level() instanceof ServerLevel sl && this.tickCount % 20 == 0) {
				switch (type) {
					case CHERRY_LOG -> sl.sendParticles(ParticleTypes.CHERRY_LEAVES, this.getX(), this.getY() + 0.6D, this.getZ(), 3, 0.2D, 0.2D, 0.2D, 0.02D);
					case BIRCH_LOG -> sl.sendParticles(ParticleTypes.YELLOW_POPLAR_LEAVES, this.getX(), this.getY() + 0.6D, this.getZ(), 3, 0.2D, 0.2D, 0.2D, 0.02D);
					case ACACIA_LOG -> sl.sendParticles(ParticleTypes.ORANGE_POPLAR_LEAVES, this.getX(), this.getY() + 0.6D, this.getZ(), 3, 0.2D, 0.2D, 0.2D, 0.02D);
					case JUNGLE_LOG -> sl.sendParticles(ParticleTypes.FALLING_SPORE_BLOSSOM, this.getX(), this.getY() + 0.6D, this.getZ(), 3, 0.2D, 0.2D, 0.2D, 0.02D);
					case MANGROVE_LOG -> sl.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, this.getX(), this.getY() + 0.6D, this.getZ(), 4, 0.2D, 0.2D, 0.2D, 0.02D);
					case CRIMSON -> sl.sendParticles(ParticleTypes.CRIMSON_SPORE, this.getX(), this.getY() + 0.5D, this.getZ(), 3, 0.2D, 0.2D, 0.2D, 0.01D);
					case WARPED -> sl.sendParticles(ParticleTypes.WARPED_SPORE, this.getX(), this.getY() + 0.5D, this.getZ(), 3, 0.2D, 0.2D, 0.2D, 0.01D);
					case OAK_LOG, DARK_OAK_LOG, SPRUCE_LOG -> sl.sendParticles(ParticleTypes.PALE_OAK_LEAVES, this.getX(), this.getY() + 0.6D, this.getZ(), 3, 0.2D, 0.2D, 0.2D, 0.02D);
					default -> {}
				}
			}

			// Natural terrain & wood passives
			if (this.tickCount % 40 == 0) {
				if (type == BlockmateType.GRASS) {
					BlockPos below = pos.below();
					if (this.level().getBlockState(below).is(Blocks.DIRT)) {
						this.level().setBlockAndUpdate(below, Blocks.GRASS_BLOCK.defaultBlockState());
					}
				} else if (type.isWood() && this.getHealth() < this.getMaxHealth()) {
					this.heal(1.0F);
				}
			}

			// Sculk: absorbs nearby XP orbs
			if (type == BlockmateType.SCULK && this.tickCount % 20 == 0) {
				var xps = this.level().getEntitiesOfClass(ExperienceOrb.class, this.getBoundingBox().inflate(6.0D));
				for (ExperienceOrb orb : xps) {
					this.addXp(orb.getValue() * 2);
					orb.discard();
					this.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.4F, 1.5F);
				}
			}

			// Luz móvil dinámica: Glowstone siempre, maderas del Nether mientras tengan la llama encendida
			int lightLevel = getEmittedLightLevel();
			if (lightLevel > 0) {
				BlockPos current = this.blockPosition();
				if (!current.equals(previousLightPos) || lightLevel != previousLightLevel) {
					if (previousLightPos != null && this.level().getBlockState(previousLightPos).is(Blocks.LIGHT)) {
						this.level().removeBlock(previousLightPos, false);
						previousLightPos = null;
					}
					if (this.level().getBlockState(current).isAir()) {
						this.level().setBlock(current, Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, lightLevel), 3);
						previousLightPos = current.immutable();
						previousLightLevel = lightLevel;
					}
				}
			} else if (previousLightPos != null) {
				cleanupLight();
			}

			// Owner passive auras
			if (this.tickCount % 20 == 0) {
				LivingEntity owner = this.getOwner();
				if (owner instanceof Player player && this.distanceToSqr(player) < 144.0D) {
					if (type == BlockmateType.STONE) {
						player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 0, false, false, true));
					} else if (type == BlockmateType.IRON) {
						player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 60, 0, false, false, true));
					} else if (type == BlockmateType.GOLD) {
						player.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 0, false, false, true));
					} else if (type == BlockmateType.EMERALD) {
						player.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 60, 0, false, false, true));
						player.addEffect(new MobEffectInstance(MobEffects.LUCK, 60, 1, false, false, true));
					} else if (type == BlockmateType.GLOWSTONE) {
						player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, false, false, true));
					}
				}

				if (type == BlockmateType.GOLD) {
					var piglins = this.level().getEntitiesOfClass(net.minecraft.world.entity.monster.piglin.Piglin.class, this.getBoundingBox().inflate(12.0D));
					for (var p : piglins) {
						if (p.getTarget() == this.getOwner() || p.getTarget() == this) {
							p.setTarget(null);
						}
					}
				}
			}
		}
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack itemstack = player.getItemInHand(hand);
		BlockmateType currentType = getBlockmateType();

		if (!this.isTame()) {
			if (currentType.isTamingItem(itemstack)) {
				if (!player.getAbilities().instabuild) {
					itemstack.shrink(1);
				}
				if (!this.level().isClientSide()) {
					if (this.getRandom().nextInt(3) == 0) {
						this.tame(player);
						this.getNavigation().stop();
						this.setTarget(null);
						this.setOrderedToSit(false);
						this.setTaskMode(Mode.FOLLOW);
						this.level().broadcastEntityEvent(this, (byte) 7);
						this.level().broadcastEntityEvent(this, EVENT_HAPPY);
					} else {
						this.level().broadcastEntityEvent(this, (byte) 6);
					}
				}
				return InteractionResult.SUCCESS;
			}
		} else if (this.isOwnedBy(player)) {

			// El silbato tiene sus propias acciones sobre el Blockmate (empaquetar / subir a la cabeza u hombro).
			// Con la mano principal vacía y el silbato en la secundaria se deja pasar para que actúe la secundaria.
			if (itemstack.is(Blockmates.BLOCKMATE_WHISTLE)
					|| (itemstack.isEmpty() && hand == InteractionHand.MAIN_HAND && player.getOffhandItem().is(Blockmates.BLOCKMATE_WHISTLE))) {
				return InteractionResult.PASS;
			}

			// Adornar con flores en la cabeza (Blockmate de Césped / Tierra)
			if (currentType == BlockmateType.GRASS) {
				if (player.isShiftKeyDown() && (itemstack.is(Items.SHEARS) || itemstack.isEmpty())) {
					if (!getFlowerHead().isEmpty()) {
						if (!this.level().isClientSide()) {
							ItemStack removed = getFlowerHead().copy();
							setFlowerHead(ItemStack.EMPTY);
							if (!player.getInventory().add(removed)) {
								this.dropItem(removed);
							}
							this.playSound(SoundEvents.SHEEP_SHEAR, 1.0F, 1.0F);
							player.sendOverlayMessage(Component.translatable("blockmates.msg.flower_removed"));
						}
						return InteractionResult.SUCCESS;
					}
				} else if (BlockmateType.isFlower(itemstack)) {
					if (!this.level().isClientSide()) {
						if (!getFlowerHead().isEmpty()) {
							ItemStack oldFlower = getFlowerHead().copy();
							if (!player.getInventory().add(oldFlower)) {
								this.dropItem(oldFlower);
							}
						}
						setFlowerHead(itemstack.copyWithCount(1));
						if (!player.getAbilities().instabuild) {
							itemstack.shrink(1);
						}
						this.playSound(SoundEvents.FLOWERING_AZALEA_PLACE, 1.0F, 1.2F);
						if (this.level() instanceof ServerLevel sl) {
							sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + this.getBbHeight() + 0.2D, this.getZ(), 8, 0.2D, 0.1D, 0.2D, 0.05D);
						}
						player.sendOverlayMessage(Component.translatable("blockmates.msg.flower_placed"));
					}
					return InteractionResult.SUCCESS;
				}
			}

			// Copper Axe scraping (debe ir antes de equipar, si no el hacha siempre se equiparía)
			if (currentType == BlockmateType.COPPER && itemstack.is(ItemTags.AXES) && (isWaxed() || getOxidationLevel() > 0)) {
				if (!this.level().isClientSide()) {
					if (isWaxed()) {
						setWaxed(false);
						this.playSound(SoundEvents.AXE_WAX_OFF.value(), 1.0F, 1.0F);
						if (this.level() instanceof ServerLevel sl) {
							sl.sendParticles(ParticleTypes.WAX_OFF, this.getX(), this.getY() + 0.5D, this.getZ(), 15, 0.3D, 0.3D, 0.3D, 0.1D);
						}
						player.sendOverlayMessage(Component.translatable("blockmates.msg.wax_removed"));
					} else {
						boolean wasStatue = isFrozenStatue();
						setOxidationLevel(getOxidationLevel() - 1);
						this.playSound(SoundEvents.AXE_SCRAPE.value(), 1.0F, 1.0F);
						if (this.level() instanceof ServerLevel sl) {
							sl.sendParticles(ParticleTypes.SCRAPE, this.getX(), this.getY() + 0.5D, this.getZ(), 15, 0.3D, 0.3D, 0.3D, 0.1D);
						}
						player.sendOverlayMessage(Component.translatable(wasStatue ? "blockmates.msg.statue_thawed" : "blockmates.msg.rust_scraped"));
					}
					itemstack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
				}
				return InteractionResult.SUCCESS;
			}

			// Equipamiento directo en combate (Armas en brazo derecho, Escudo en brazo izquierdo)
			if (itemstack.is(Items.SHIELD)) {
				if (!this.level().isClientSide()) {
					ItemStack oldShield = this.getOffhandItem().copy();
					this.setItemInHand(InteractionHand.OFF_HAND, itemstack.split(1));
					if (!oldShield.isEmpty() && !player.getInventory().add(oldShield)) {
						this.dropItem(oldShield);
					}
					syncEquipmentToInventory();
					this.playSound(SoundEvents.ARMOR_EQUIP_GENERIC.value(), 1.0F, 1.0F);
					player.sendOverlayMessage(Component.translatable("blockmates.msg.shield_equipped"));
				}
				return InteractionResult.SUCCESS;
			}

			if (BlockmateMenu.isEquipable(itemstack)) {
				if (!this.level().isClientSide()) {
					ItemStack oldWeapon = this.getMainHandItem().copy();
					this.setItemInHand(InteractionHand.MAIN_HAND, itemstack.split(1));
					if (!oldWeapon.isEmpty() && !player.getInventory().add(oldWeapon)) {
						this.dropItem(oldWeapon);
					}
					syncEquipmentToInventory();
					this.playSound(SoundEvents.ARMOR_EQUIP_GENERIC.value(), 1.0F, 1.0F);
					player.sendOverlayMessage(Component.translatable("blockmates.msg.weapon_equipped"));
				}
				return InteractionResult.SUCCESS;
			}

			// Nether Woods ignition
			if (currentType.isNetherWood() && (itemstack.is(Items.FLINT_AND_STEEL) || itemstack.is(Items.FIRE_CHARGE)) && !isLit()) {
				if (!this.level().isClientSide()) {
					setLit(true);
					this.playSound(SoundEvents.FLINTANDSTEEL_USE, 1.0F, 1.0F);
					if (this.level() instanceof ServerLevel sl) {
						sl.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + this.getBbHeight() + 0.1D, this.getZ(), 10, 0.1D, 0.1D, 0.1D, 0.05D);
					}
					if (itemstack.is(Items.FLINT_AND_STEEL)) {
						itemstack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
					} else if (!player.getAbilities().instabuild) {
						itemstack.shrink(1);
					}
					player.sendOverlayMessage(Component.translatable("blockmates.msg.ignited"));
				}
				return InteractionResult.SUCCESS;
			}

			// Copper Honeycomb waxing
			if (currentType == BlockmateType.COPPER && itemstack.is(Items.HONEYCOMB) && !isWaxed()) {
				if (!player.getAbilities().instabuild) {
					itemstack.shrink(1);
				}
				if (!this.level().isClientSide()) {
					setWaxed(true);
					this.playSound(SoundEvents.HONEYCOMB_WAX_ON, 1.0F, 1.0F);
					if (this.level() instanceof ServerLevel sl) {
						sl.sendParticles(ParticleTypes.WAX_ON, this.getX(), this.getY() + 0.5D, this.getZ(), 15, 0.3D, 0.3D, 0.3D, 0.1D);
					}
					player.sendOverlayMessage(Component.translatable("blockmates.msg.waxed"));
				}
				return InteractionResult.SUCCESS;
			}

			// Chest equipping
			if (!hasChest() && (itemstack.is(Items.CHEST) || itemstack.is(Items.BARREL))) {
				if (!player.getAbilities().instabuild) {
					itemstack.shrink(1);
				}
				if (!this.level().isClientSide()) {
					setHasChest(true);
					this.playSound(SoundEvents.DONKEY_CHEST, 1.0F, 1.0F);
					player.sendOverlayMessage(Component.translatable("blockmates.msg.chest_equipped"));
				}
				return InteractionResult.SUCCESS;
			}

			// Shift + Click: Abre la GUI
			if (player.isShiftKeyDown()) {
				if (!this.level().isClientSide()) {
					syncEquipmentToInventory();
					player.openMenu(this);
				}
				return InteractionResult.SUCCESS;
			}

			// Alimentar para curar y subir de nivel
			if (currentType.isFood(itemstack)) {
				if (!player.getAbilities().instabuild) {
					itemstack.shrink(1);
				}
				if (!this.level().isClientSide()) {
					this.heal(4.0F);
					addXp(15);
					this.level().broadcastEntityEvent(this, (byte) 7);
					this.level().broadcastEntityEvent(this, EVENT_HAPPY);
				}
				this.playSound(SoundEvents.GENERIC_EAT.value(), 1.0F, 1.0F);
				return InteractionResult.SUCCESS;
			}

			// Evolución a otro tipo de Blockmate
			for (BlockmateType targetType : BlockmateType.values()) {
				if (targetType != currentType && targetType.isFood(itemstack)) {
					// Regla Élite: Netherite SOLO puede evolucionar desde Diamante
					if (targetType == BlockmateType.NETHERITE && currentType != BlockmateType.DIAMOND) {
						continue;
					}
					if (!player.getAbilities().instabuild) {
						itemstack.shrink(1);
					}
					if (!this.level().isClientSide()) {
						this.setBlockmateType(targetType);
						if (targetType != BlockmateType.STONE) {
							Containers.dropContents(this.level(), this, this.furnace);
							this.furnace.clearContent();
						}
						addXp(30);
						this.level().broadcastEntityEvent(this, (byte) 7);
						this.level().broadcastEntityEvent(this, EVENT_CELEBRATE);
						player.sendOverlayMessage(Component.translatable("blockmates.msg.evolved", targetType.getDisplayName()));
					}
					this.playSound(SoundEvents.ANVIL_USE, 0.8F, 1.2F);
					return InteractionResult.SUCCESS;
				}
			}

			// Clic derecho con la mano vacía: menú de acciones
			if (itemstack.isEmpty() && hand == InteractionHand.MAIN_HAND) {
				if (!this.level().isClientSide()) {
					openActionMenu(player);
				}
				return InteractionResult.SUCCESS;
			}
		}

		// Los Blockmates no se crían ni crecen: evita la lógica de alimentación de Animal (amor / envejecimiento forzado).
		if (this.isFood(itemstack)) {
			return InteractionResult.PASS;
		}

		return super.mobInteract(player, hand);
	}

	@Override
	public boolean canFallInLove() {
		return false;
	}

	private void openActionMenu(Player player) {
		player.openMenu(new SimpleMenuProvider((syncId, inventory, user) -> new BlockmateActionMenu(syncId, menuData(), this), getDisplayName()));
	}

	@Override
	public AbstractContainerMenu createMenu(int syncId, Inventory playerInv, Player player) {
		return new BlockmateMenu(syncId, playerInv, this.inventory, menuData(), this);
	}

	/** Datos en vivo: el menú los sincroniza con el cliente mientras está abierto. */
	private ContainerData menuData() {
		return new ContainerData() {
			@Override
			public int get(int index) {
				return switch (index) {
					case 0 -> getBlockmateLevel();
					case 1 -> getXp();
					case 2 -> getXpForNextLevel();
					case 3 -> getTaskMode().ordinal();
					case 4 -> (int) Math.ceil(getHealth());
					case 5 -> (int) Math.ceil(getMaxHealth());
					case 6 -> hasBackpack() ? 1 : 0;
					case 7 -> getId() & 0xFFFF;
					case 8 -> getId() >>> 16;
					default -> 0;
				};
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return 9;
			}
		};
	}

	@Override
	public void die(DamageSource damageSource) {
		super.die(damageSource);
		cleanupLight();
		if (!this.level().isClientSide()) {
			if (getBlockmateType() != BlockmateType.OBSIDIAN || !isTame()) {
				this.syncEquipmentToInventory();
				Containers.dropContents(this.level(), this, this.inventory);
				Containers.dropContents(this.level(), this, this.furnace);
				if (hasChest()) {
					this.dropItem(new ItemStack(Items.CHEST));
				}
				if (!getFlowerHead().isEmpty()) {
					this.dropItem(getFlowerHead());
				}
			}
		}
	}

	@Override
	public void remove(RemovalReason reason) {
		super.remove(reason);
		cleanupLight();
	}

	private void cleanupLight() {
		if (previousLightPos != null && this.level().getBlockState(previousLightPos).is(Blocks.LIGHT)) {
			this.level().removeBlock(previousLightPos, false);
		}
		previousLightPos = null;
		previousLightLevel = 0;
	}

	/**
	 * Compatibilidad con inventarios guardados antes de que se serializaran los componentes completos del objeto.
	 */
	private static void readLegacyStack(String id, int count, Consumer<ItemStack> consumer) {
		var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
		if (item != null && item != Items.AIR) {
			consumer.accept(new ItemStack(item, Math.max(1, count)));
		}
	}

	public void writeToItemCompound(CompoundTag tag) {
		this.syncEquipmentToInventory();
		RegistryOps<Tag> ops = this.registryAccess().createSerializationContext(NbtOps.INSTANCE);
		tag.putString("BlockmateType", this.getBlockmateType().getName());
		tag.putInt("BlockmateLevel", this.getBlockmateLevel());
		tag.putInt("BlockmateXP", this.getXp());
		tag.putInt("BlockmateMode", this.getTaskMode().ordinal());
		tag.putInt("OxidationLevel", this.getOxidationLevel());
		tag.putBoolean("IsWaxed", this.isWaxed());
		tag.putBoolean("HasChest", this.hasChest());
		tag.putBoolean("IsLit", this.isLit());
		tag.putString("FlowerHead", this.entityData.get(FLOWER_HEAD));

		if (guardCenterPos != null) {
			tag.putLong("GuardPos", guardCenterPos.asLong());
		}

		ListTag itemsTag = new ListTag();
		for (int i = 0; i < this.inventory.getContainerSize(); ++i) {
			ItemStack itemstack = this.inventory.getItem(i);
			if (!itemstack.isEmpty()) {
				CompoundTag itemTag = new CompoundTag();
				itemTag.putByte("Slot", (byte) i);
				ItemStack.CODEC.encodeStart(ops, itemstack).result().ifPresent(encoded -> itemTag.put("Item", encoded));
				itemsTag.add(itemTag);
			}
		}
		tag.put("BlockmateInventory", itemsTag);

		ListTag furnaceTag = new ListTag();
		for (int i = 0; i < this.furnace.getContainerSize(); ++i) {
			ItemStack stack = this.furnace.getItem(i);
			if (!stack.isEmpty()) {
				CompoundTag itemTag = new CompoundTag();
				itemTag.putByte("Slot", (byte) i);
				ItemStack.CODEC.encodeStart(ops, stack).result().ifPresent(encoded -> itemTag.put("Item", encoded));
				furnaceTag.add(itemTag);
			}
		}
		tag.put("BlockmateFurnace", furnaceTag);
	}

	public void readFromItemCompound(CompoundTag tag) {
		RegistryOps<Tag> ops = this.registryAccess().createSerializationContext(NbtOps.INSTANCE);
		if (tag.contains("BlockmateType")) {
			this.setBlockmateType(BlockmateType.fromName(tag.getStringOr("BlockmateType", "grass")));
		}
		if (tag.contains("BlockmateLevel")) {
			this.setBlockmateLevel(tag.getIntOr("BlockmateLevel", 1));
		}
		if (tag.contains("BlockmateXP")) {
			this.setXp(tag.getIntOr("BlockmateXP", 0));
		}
		if (tag.contains("BlockmateMode")) {
			this.setTaskMode(Mode.fromId(tag.getIntOr("BlockmateMode", 0)));
		}
		if (tag.contains("OxidationLevel")) {
			this.setOxidationLevel(tag.getIntOr("OxidationLevel", 0));
		}
		if (tag.contains("IsWaxed")) {
			this.setWaxed(tag.getBooleanOr("IsWaxed", false));
		}
		if (tag.contains("HasChest")) {
			this.setHasChest(tag.getBooleanOr("HasChest", false));
		}
		if (tag.contains("IsLit")) {
			this.setLit(tag.getBooleanOr("IsLit", false));
		}
		if (tag.contains("FlowerHead")) {
			this.entityData.set(FLOWER_HEAD, tag.getStringOr("FlowerHead", ""));
		}
		if (tag.contains("GuardPos")) {
			this.guardCenterPos = BlockPos.of(tag.getLongOr("GuardPos", 0L));
		}

		if (tag.contains("BlockmateInventory")) {
			ListTag itemsTag = tag.getListOrEmpty("BlockmateInventory");
			for (int i = 0; i < itemsTag.size(); ++i) {
				CompoundTag itemTag = itemsTag.getCompoundOrEmpty(i);
				int slot = itemTag.getByteOr("Slot", (byte) 0) & 255;
				if (slot < this.inventory.getContainerSize()) {
					if (itemTag.get("Item") instanceof CompoundTag stackTag) {
						ItemStack.CODEC.parse(ops, stackTag).result().ifPresent(stack -> this.inventory.setItem(slot, stack));
					} else {
						readLegacyStack(itemTag.getStringOr("id", "minecraft:air"), itemTag.getIntOr("count", 1), stack -> this.inventory.setItem(slot, stack));
					}
				}
			}
			syncInventoryToEquipment();
		}

		ListTag furnaceTag = tag.getListOrEmpty("BlockmateFurnace");
		for (int i = 0; i < furnaceTag.size(); ++i) {
			CompoundTag itemTag = furnaceTag.getCompoundOrEmpty(i);
			int slot = itemTag.getByteOr("Slot", (byte) 0) & 255;
			if (slot < this.furnace.getContainerSize() && itemTag.get("Item") instanceof CompoundTag stackTag) {
				ItemStack.CODEC.parse(ops, stackTag).result().ifPresent(stack -> this.furnace.setItem(slot, stack));
			}
		}
	}

	@Override
	public void addAdditionalSaveData(ValueOutput output) {
		this.syncEquipmentToInventory();
		super.addAdditionalSaveData(output);
		output.putString("BlockmateType", this.getBlockmateType().getName());
		output.putInt("BlockmateLevel", this.getBlockmateLevel());
		output.putInt("BlockmateXP", this.getXp());
		output.putInt("BlockmateMode", this.getTaskMode().ordinal());
		output.putInt("OxidationLevel", this.getOxidationLevel());
		output.putBoolean("IsWaxed", this.isWaxed());
		output.putBoolean("HasChest", this.hasChest());
		output.putBoolean("IsLit", this.isLit());
		for (int i = 0; i < 4; i++) {
			output.putInt("Furnace" + i, this.furnace.data.get(i));
		}
		ValueOutput.ValueOutputList furnaceList = output.childrenList("BlockmateFurnace");
		for (int i = 0; i < this.furnace.getContainerSize(); ++i) {
			ItemStack stack = this.furnace.getItem(i);
			if (!stack.isEmpty()) {
				ValueOutput itemOut = furnaceList.addChild();
				itemOut.putByte("Slot", (byte) i);
				itemOut.store("Item", ItemStack.CODEC, stack);
			}
		}
		output.putString("FlowerHead", this.entityData.get(FLOWER_HEAD));

		if (guardCenterPos != null) {
			output.putLong("GuardPos", guardCenterPos.asLong());
		}

		ValueOutput.ValueOutputList invList = output.childrenList("BlockmateInventory");
		for (int i = 0; i < this.inventory.getContainerSize(); ++i) {
			ItemStack itemstack = this.inventory.getItem(i);
			if (!itemstack.isEmpty()) {
				ValueOutput itemOut = invList.addChild();
				itemOut.putByte("Slot", (byte) i);
				itemOut.store("Item", ItemStack.CODEC, itemstack);
			}
		}
	}

	@Override
	public void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		input.getString("BlockmateType").ifPresent(typeStr -> this.setBlockmateType(BlockmateType.fromName(typeStr)));
		this.setBlockmateLevel(input.getIntOr("BlockmateLevel", 1));
		this.setXp(input.getIntOr("BlockmateXP", 0));
		this.setTaskMode(Mode.fromId(input.getIntOr("BlockmateMode", 0)));
		this.setOxidationLevel(input.getIntOr("OxidationLevel", 0));
		this.setWaxed(input.getBooleanOr("IsWaxed", false));
		this.setHasChest(input.getBooleanOr("HasChest", false));
		this.setLit(input.getBooleanOr("IsLit", false));
		for (int i = 0; i < 4; i++) {
			this.furnace.data.set(i, input.getIntOr("Furnace" + i, 0));
		}
		input.childrenList("BlockmateFurnace").ifPresent(list -> {
			for (ValueInput itemIn : list) {
				int slot = itemIn.getByteOr("Slot", (byte) 0) & 255;
				if (slot < this.furnace.getContainerSize()) {
					itemIn.read("Item", ItemStack.CODEC).ifPresent(stack -> this.furnace.setItem(slot, stack));
				}
			}
		});
		this.entityData.set(FLOWER_HEAD, input.getStringOr("FlowerHead", ""));
		input.getLong("GuardPos").ifPresent(posLong -> this.guardCenterPos = BlockPos.of(posLong));

		input.childrenList("BlockmateInventory").ifPresent(invList -> {
			for (ValueInput itemIn : invList) {
				int slot = itemIn.getByteOr("Slot", (byte) 0) & 255;
				if (slot >= 0 && slot < this.inventory.getContainerSize()) {
					Optional<ItemStack> stored = itemIn.read("Item", ItemStack.CODEC);
					if (stored.isPresent()) {
						this.inventory.setItem(slot, stored.get());
					} else {
						itemIn.getString("id").ifPresent(idStr -> readLegacyStack(idStr, itemIn.getIntOr("count", 1), stack -> this.inventory.setItem(slot, stack)));
					}
				}
			}
			syncInventoryToEquipment();
		});
	}

	@Override
	public boolean doHurtTarget(ServerLevel level, Entity target) {
		if (isFrozenStatue()) {
			return false;
		}

		// Diamante: 35% de golpe crítico (+6 de daño), aplicado dentro del mismo golpe para no chocar con la invulnerabilidad del objetivo
		var attackAttr = this.getAttribute(Attributes.ATTACK_DAMAGE);
		double baseAttack = attackAttr != null ? attackAttr.getBaseValue() : 0.0D;
		boolean critical = attackAttr != null && getBlockmateType() == BlockmateType.DIAMOND && this.getRandom().nextFloat() < 0.35F;
		if (critical) {
			attackAttr.setBaseValue(baseAttack + 6.0D);
		}
		boolean success = super.doHurtTarget(level, target);
		if (critical) {
			attackAttr.setBaseValue(baseAttack);
		}
		if (success) {
			addXp(5);
			BlockmateType type = getBlockmateType();

			// Nether wood flaming hit
			if (type.isNetherWood() && isLit()) {
				target.igniteForSeconds(4.0F);
			}

			// El daño del arma ya se suma vía los modificadores de atributos del objeto equipado
			// (un segundo hurtServer quedaría anulado por los fotogramas de invulnerabilidad), así que solo se añade el sonido.
			ItemStack weapon = this.getMainHandItem();
			if (weapon.is(ItemTags.SWORDS)) {
				this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.0F);
			} else if (weapon.is(ItemTags.AXES)) {
				this.playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.0F, 1.0F);
			}

			if (type == BlockmateType.SLIME && target instanceof LivingEntity living) {
				living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1));
				this.heal(1.0F);
				this.playSound(SoundEvents.SLIME_ATTACK, 1.0F, 1.0F);
				this.playSound(SoundEvents.HONEY_BLOCK_SLIDE, 0.8F, 1.2F);
			} else if (type == BlockmateType.NETHERITE) {
				// Golpe pesado: el que más daño hace, pero sin fuego
				this.playSound(SoundEvents.NETHERITE_BLOCK_HIT, 1.0F, 0.8F);
			} else if (type == BlockmateType.DIAMOND) {
				if (critical) {
					level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 0.5D, target.getZ(), 12, 0.3D, 0.3D, 0.3D, 0.1D);
					this.playSound(SoundEvents.PLAYER_ATTACK_CRIT, 1.0F, 1.2F);
				}
			} else if (type == BlockmateType.LAPIS) {
				level.addFreshEntity(new ExperienceOrb(level, target.getX(), target.getY(), target.getZ(), 6));
			}
		}
		return success;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource damageSource) {
		return getBlockmateType().getHurtSound();
	}

	@Override
	protected SoundEvent getDeathSound() {
		return getBlockmateType().getDeathSound();
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		this.playSound(getBlockmateType().getStepSound(), 0.35F, 1.0F);
	}

	@Nullable
	@Override
	public AgeableMob getBreedOffspring(ServerLevel serverLevel, AgeableMob ageableMob) {
		return null;
	}

	@Override
	public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, @Nullable SpawnGroupData spawnGroupData) {
		SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnReason, spawnGroupData);

		// Asignación de tipos orgánicos según bioma y entorno al aparecer naturalmente en el mundo
		Holder<Biome> biomeHolder = level.getBiome(this.blockPosition());
		BlockPos pos = this.blockPosition();

		if (biomeHolder.is(Biomes.DEEP_DARK) || level.getBlockState(pos.below()).is(Blocks.SCULK)) {
			this.setBlockmateType(BlockmateType.SCULK);
		} else if (biomeHolder.is(Biomes.SWAMP)) {
			this.setBlockmateType(this.random.nextBoolean() ? BlockmateType.SLIME : BlockmateType.OAK_LOG);
		} else if (biomeHolder.is(Biomes.MANGROVE_SWAMP)) {
			this.setBlockmateType(BlockmateType.MANGROVE_LOG);
		} else if (biomeHolder.is(Biomes.CHERRY_GROVE)) {
			this.setBlockmateType(BlockmateType.CHERRY_LOG);
		} else if (biomeHolder.is(Biomes.BIRCH_FOREST) || biomeHolder.is(Biomes.OLD_GROWTH_BIRCH_FOREST)) {
			this.setBlockmateType(BlockmateType.BIRCH_LOG);
		} else if (biomeHolder.is(Biomes.DARK_FOREST)) {
			this.setBlockmateType(BlockmateType.DARK_OAK_LOG);
		} else if (biomeHolder.is(Biomes.JUNGLE) || biomeHolder.is(Biomes.SPARSE_JUNGLE) || biomeHolder.is(Biomes.BAMBOO_JUNGLE)) {
			this.setBlockmateType(BlockmateType.JUNGLE_LOG);
		} else if (biomeHolder.is(Biomes.TAIGA) || biomeHolder.is(Biomes.SNOWY_TAIGA) || biomeHolder.is(Biomes.OLD_GROWTH_PINE_TAIGA) || biomeHolder.is(Biomes.OLD_GROWTH_SPRUCE_TAIGA)) {
			this.setBlockmateType(BlockmateType.SPRUCE_LOG);
		} else if (biomeHolder.is(Biomes.SAVANNA) || biomeHolder.is(Biomes.SAVANNA_PLATEAU) || biomeHolder.is(Biomes.WINDSWEPT_SAVANNA)) {
			this.setBlockmateType(BlockmateType.ACACIA_LOG);
		} else if (biomeHolder.is(Biomes.CRIMSON_FOREST)) {
			this.setBlockmateType(BlockmateType.CRIMSON);
		} else if (biomeHolder.is(Biomes.WARPED_FOREST)) {
			this.setBlockmateType(BlockmateType.WARPED);
		} else if (pos.getY() < 55 || level.getBlockState(pos.below()).is(Blocks.STONE) || level.getBlockState(pos.below()).is(Blocks.DEEPSLATE)) {
			this.setBlockmateType(BlockmateType.STONE);
		} else {
			this.setBlockmateType(BlockmateType.GRASS);
			// 35% de probabilidad de tener una flor silvestre en la cabeza
			if (this.random.nextFloat() < 0.35F) {
				ItemStack[] wildFlowers = new ItemStack[]{
						new ItemStack(Items.DANDELION),
						new ItemStack(Items.POPPY),
						new ItemStack(Items.BLUE_ORCHID),
						new ItemStack(Items.ALLIUM),
						new ItemStack(Items.AZURE_BLUET),
						new ItemStack(Items.OXEYE_DAISY),
						new ItemStack(Items.CORNFLOWER)
				};
				ItemStack chosenFlower = wildFlowers[this.random.nextInt(wildFlowers.length)];
				this.setFlowerHead(chosenFlower);
			}
		}

		this.setBlockmateLevel(1);
		this.setXp(0);
		return data;
	}

	static class BlockmateMeleeAttackGoal extends MeleeAttackGoal {
		private final BlockmateEntity blockmate;

		public BlockmateMeleeAttackGoal(BlockmateEntity blockmate, double speed, boolean followingTargetEvenIfNotSeen) {
			super(blockmate, speed, followingTargetEvenIfNotSeen);
			this.blockmate = blockmate;
		}

		@Override
		public boolean canUse() {
			return !this.blockmate.isHoldingRangedWeapon() && !this.blockmate.isFrozenStatue() && super.canUse();
		}

		@Override
		public boolean canContinueToUse() {
			return !this.blockmate.isHoldingRangedWeapon() && !this.blockmate.isFrozenStatue() && super.canContinueToUse();
		}
	}

	static class BlockmateRangedAttackGoal extends RangedAttackGoal {
		private final BlockmateEntity blockmate;

		public BlockmateRangedAttackGoal(BlockmateEntity blockmate, double speed, int attackInterval, float attackRadius) {
			super(blockmate, speed, attackInterval, attackRadius);
			this.blockmate = blockmate;
		}

		@Override
		public boolean canUse() {
			return this.blockmate.isHoldingRangedWeapon() && !this.blockmate.isFrozenStatue() && super.canUse();
		}

		@Override
		public boolean canContinueToUse() {
			return this.blockmate.isHoldingRangedWeapon() && !this.blockmate.isFrozenStatue() && super.canContinueToUse();
		}
	}

	static class BlockmateFollowOwnerGoal extends FollowOwnerGoal {
		private final BlockmateEntity blockmate;

		public BlockmateFollowOwnerGoal(BlockmateEntity blockmate, double speed, float startDist, float stopDist) {
			super(blockmate, speed, startDist, stopDist);
			this.blockmate = blockmate;
		}

		@Override
		public boolean canUse() {
			return this.blockmate.getTaskMode() == Mode.FOLLOW && !this.blockmate.isFrozenStatue() && super.canUse();
		}

		@Override
		public boolean canContinueToUse() {
			return this.blockmate.getTaskMode() == Mode.FOLLOW && !this.blockmate.isFrozenStatue() && super.canContinueToUse();
		}
	}

	static class BlockmateGuardGoal extends Goal {
		private final BlockmateEntity blockmate;
		private final double speed;

		public BlockmateGuardGoal(BlockmateEntity blockmate, double speed) {
			this.blockmate = blockmate;
			this.speed = speed;
		}

		@Override
		public boolean canUse() {
			return this.blockmate.getTaskMode() == Mode.GUARD && !this.blockmate.isFrozenStatue() && this.blockmate.guardCenterPos != null;
		}

		@Override
		public void tick() {
			if (this.blockmate.guardCenterPos != null) {
				double distSq = this.blockmate.distanceToSqr(Vec3.atCenterOf(this.blockmate.guardCenterPos));
				if (distSq > 100.0D) {
					this.blockmate.getNavigation().moveTo(
							this.blockmate.guardCenterPos.getX() + 0.5D,
							this.blockmate.guardCenterPos.getY(),
							this.blockmate.guardCenterPos.getZ() + 0.5D,
							this.speed
					);
				}
			}
		}
	}

	/**
	 * Busca monstruos por iniciativa propia solo si está domesticado y en modo Guardia, y solo dentro del radio de su puesto.
	 * En el resto de modos únicamente defiende a su dueño o responde a quien lo ataca.
	 */
	static class BlockmateGuardTargetGoal extends NearestAttackableTargetGoal<Monster> {
		private static final double GUARD_RADIUS_SQR = 12.0D * 12.0D;
		private final BlockmateEntity blockmate;

		public BlockmateGuardTargetGoal(BlockmateEntity blockmate) {
			super(blockmate, Monster.class, true);
			this.blockmate = blockmate;
		}

		private boolean guarding() {
			return this.blockmate.isTame() && this.blockmate.getTaskMode() == Mode.GUARD && this.blockmate.guardCenterPos != null
					&& !this.blockmate.isFrozenStatue();
		}

		private boolean insideGuardArea(LivingEntity entity) {
			return Vec3.atCenterOf(this.blockmate.guardCenterPos).distanceToSqr(entity.position()) <= GUARD_RADIUS_SQR;
		}

		@Override
		public boolean canUse() {
			if (!guarding() || !super.canUse()) {
				return false;
			}
			if (this.target == null || !insideGuardArea(this.target)) {
				this.target = null;
				return false;
			}
			return true;
		}

		@Override
		public boolean canContinueToUse() {
			LivingEntity current = this.blockmate.getTarget();
			return guarding() && current != null && insideGuardArea(current) && super.canContinueToUse();
		}
	}
}