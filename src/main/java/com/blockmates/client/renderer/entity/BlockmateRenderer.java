package com.blockmates.client.renderer.entity;

import com.blockmates.client.anim.BlockmateAnimator;
import com.blockmates.client.renderer.entity.layer.BlockmateAccessoryLayer;
import com.blockmates.client.renderer.entity.model.BlockmateModel;
import com.blockmates.client.renderer.entity.state.BlockmateRenderState;
import com.blockmates.client.renderer.entity.state.WeaponKind;
import com.blockmates.entity.blockmate.BlockmateEntity;
import com.blockmates.entity.blockmate.BlockmateType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.component.DataComponents;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class BlockmateRenderer extends MobRenderer<BlockmateEntity, BlockmateRenderState, BlockmateModel> {

	private final ItemModelResolver itemModelResolver;

	public BlockmateRenderer(EntityRendererProvider.Context context) {
		super(context, new BlockmateModel(context.bakeLayer(BlockmateModel.LAYER_LOCATION)), 0.35F);
		this.itemModelResolver = context.getItemModelResolver();
		this.addLayer(new ItemInHandLayer<>(this));
		this.addLayer(new BlockmateAccessoryLayer(this));
	}

	@Override
	public BlockmateRenderState createRenderState() {
		return new BlockmateRenderState();
	}

	/** Mojado, más oscuro (como el lobo). */
	@Override
	protected int getModelTint(BlockmateRenderState state) {
		return wetTint(state);
	}

	public static int wetTint(BlockmateRenderState state) {
		float shade = state.wetShade;
		return shade >= 1.0F ? -1 : ARGB.colorFromFloat(1.0F, shade, shade, shade);
	}

	@Override
	public void extractRenderState(BlockmateEntity entity, BlockmateRenderState state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		extractBlockmateState(entity, state, this.itemModelResolver, partialTicks);
	}

	/**
	 * Rellena los datos propios del Blockmate. Es estático porque también lo usa la capa que dibuja
	 * al Blockmate "puesto" en la cabeza del jugador.
	 */
	public static void extractBlockmateState(BlockmateEntity entity, BlockmateRenderState state, ItemModelResolver resolver, float partialTicks) {
		ArmedEntityRenderState.extractArmedEntityRenderState(entity, state, resolver, partialTicks);

		state.type = entity.getBlockmateType();
		state.oxidationLevel = entity.getOxidationLevel();
		state.hasChest = entity.hasChest();
		state.isLit = entity.isLit();
		state.isFrozenStatue = entity.isFrozenStatue();
		state.isSitting = entity.isInSittingPose() || entity.isSleepingWithOwner();
		state.level = entity.getBlockmateLevel();
		state.hp = (int) Math.ceil(entity.getHealth());
		state.maxHp = (int) Math.ceil(entity.getMaxHealth());
		state.flowerHead = entity.getFlowerHead();
		state.clinging = entity.isMountedOnOwner();
		state.mainKind = WeaponKind.of(entity.getMainHandItem());
		state.offKind = WeaponKind.of(entity.getOffhandItem());
		state.aggressive = entity.isAggressive();
		state.blockTicks = entity.blockTicks;
		state.wetShade = entity.getWetShade(partialTicks);
		resolver.updateForTopItem(state.flowerState, state.flowerHead, ItemDisplayContext.FIXED, entity.level(), entity, entity.getId());
		resolver.updateForTopItem(state.chestState, entity.hasChest() ? new ItemStack(Items.CHEST) : ItemStack.EMPTY, ItemDisplayContext.FIXED, entity.level(), entity, entity.getId());
		resolver.updateForTopItem(state.foodState, entity.getEatingItem(), ItemDisplayContext.FIXED, entity.level(), entity, entity.getId());

		// Llama real (modelo de fuego con la textura animada vanilla) sobre la cabeza de las maderas del Nether encendidas
		ItemStack flame = ItemStack.EMPTY;
		if (entity.isLit() && entity.getBlockmateType().isNetherWood()) {
			flame = new ItemStack(Items.STICK);
			flame.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("blockmates", entity.getBlockmateType() == BlockmateType.WARPED ? "flame_soul" : "flame_fire"));
		}
		resolver.updateForTopItem(state.fireState, flame, ItemDisplayContext.FIXED, entity.level(), entity, entity.getId());

		state.carrySlot = entity.getCarrySlot();
		state.carryFlight = entity.getCarryFlight();

		// Animación procedural: una por Blockmate, con su propio ritmo, resortes y gestos
		if (state.isFrozenStatue) {
			state.anim.reset();
		} else {
			state.anim.copyFrom(BlockmateAnimator.of(entity.getId()).update(animationInput(entity)));
		}
	}

	private static final BlockmateAnimator.Input INPUT = new BlockmateAnimator.Input();

	/**
	 * Lo que la animación necesita saber del Blockmate (y de quien lo lleva) en este cuadro. Usa la fracción de tick del
	 * cuadro y no la de la pasada: el muñeco de las pantallas y la capa del jugador piden otra, y así todas las pasadas
	 * de un mismo cuadro ven lo mismo (y la animación avanza una sola vez por cuadro).
	 */
	private static BlockmateAnimator.Input animationInput(BlockmateEntity entity) {
		float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		BlockmateAnimator.Input in = INPUT;
		in.clock = entity.tickCount + (double) partial;
		in.gui = false;
		in.x = Mth.lerp(partial, entity.xo, entity.getX());
		in.y = Mth.lerp(partial, entity.yo, entity.getY());
		in.z = Mth.lerp(partial, entity.zo, entity.getZ());
		in.bodyYaw = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot);
		in.walkPos = entity.walkAnimation.position(partial);
		in.walkSpeed = entity.walkAnimation.speed(partial);
		in.onGround = entity.onGround();
		in.inWater = entity.isInWater();
		in.wet = entity.isWet();
		in.shakeProgress = entity.isShaking() ? entity.getShakeProgress(partial) : -1.0F;
		// Agua sobre sus pies en píxeles del modelo (el modelo mide 24 px de alto a escala 1)
		in.waterDepth = in.inWater ? (float) entity.getFluidHeight(FluidTags.WATER) * 16.0F / Math.max(0.1F, entity.getScale()) : 0.0F;
		// Dormido junto a su dueño: sentado y dormido
		in.cuddling = entity.isSleepingWithOwner();
		in.sitting = entity.isInSittingPose() || in.cuddling;
		in.sleepy = (in.sitting && entity.level().isDarkOutside()) || in.cuddling;
		in.lowHealth = entity.getHealth() < entity.getMaxHealth() * 0.3F;
		in.aggressive = entity.isAggressive();
		in.interested = entity.isInterested();
		in.hurtTime = entity.hurtTime;
		in.happyTicks = entity.happyTicks;
		in.eatTicks = entity.eatTicks;
		in.wakeTicks = entity.wakeTicks;
		in.greetTicks = entity.greetTicks;
		in.scaredTicks = entity.scaredTicks;
		in.dancing = entity.isDancing();
		in.celebrateTicks = entity.celebrateTicks;
		in.mainKind = WeaponKind.of(entity.getMainHandItem());
		in.offKind = WeaponKind.of(entity.getOffhandItem());
		in.type = entity.getBlockmateType();
		in.oxidation = entity.getOxidationLevel();
		in.carrySlot = entity.getCarrySlot();
		in.carryFlight = entity.getCarryFlight();
		if (in.carrySlot != BlockmateEntity.CARRY_NONE && entity.getOwner() instanceof Player carrier) {
			in.carrierX = Mth.lerp(partial, carrier.xo, carrier.getX());
			in.carrierY = Mth.lerp(partial, carrier.yo, carrier.getY());
			in.carrierZ = Mth.lerp(partial, carrier.zo, carrier.getZ());
			in.carrierYaw = Mth.rotLerp(partial, carrier.yBodyRotO, carrier.yBodyRot);
			in.carrierWalkPos = carrier.walkAnimation.position(partial);
			in.carrierWalkSpeed = carrier.walkAnimation.speed(partial);
			in.carrierOnGround = carrier.onGround();
			in.carrierCrouching = carrier.isCrouching();
		} else {
			in.carrierX = in.x;
			in.carrierY = in.y;
			in.carrierZ = in.z;
			in.carrierYaw = in.bodyYaw;
			in.carrierWalkPos = 0.0F;
			in.carrierWalkSpeed = 0.0F;
			in.carrierOnGround = true;
			in.carrierCrouching = false;
		}
		return in;
	}

	/**
	 * Cuando va puesto en la cabeza lo dibuja la capa del jugador, así que aquí no se dibuja dos veces.
	 */
	@Override
	public boolean shouldRender(BlockmateEntity entity, Frustum frustum, double x, double y, double z, float partialTicks) {
		return !entity.isMountedOnOwner() && super.shouldRender(entity, frustum, x, y, z, partialTicks);
	}

	@Override
	public Identifier getTextureLocation(BlockmateRenderState state) {
		if (state.type == BlockmateType.COPPER) {
			return state.type.getTexture(state.oxidationLevel);
		}
		return state.type.getTexture();
	}
}
