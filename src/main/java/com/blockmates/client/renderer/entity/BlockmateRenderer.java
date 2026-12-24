package com.blockmates.client.renderer.entity;

import com.blockmates.client.renderer.entity.layer.BlockmateAccessoryLayer;
import com.blockmates.client.renderer.entity.model.BlockmateModel;
import com.blockmates.client.renderer.entity.state.BlockmateRenderState;
import com.blockmates.client.renderer.entity.state.WeaponKind;
import com.blockmates.entity.blockmate.BlockmateEntity;
import com.blockmates.entity.blockmate.BlockmateType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.component.DataComponents;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.resources.Identifier;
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
		state.isSitting = entity.isOrderedToSit();
		state.level = entity.getBlockmateLevel();
		state.hp = (int) Math.ceil(entity.getHealth());
		state.maxHp = (int) Math.ceil(entity.getMaxHealth());
		state.flowerHead = entity.getFlowerHead();
		state.clinging = entity.isMountedOnOwner();
		state.seed = entity.getId();
		state.mainKind = WeaponKind.of(entity.getMainHandItem());
		state.offKind = WeaponKind.of(entity.getOffhandItem());
		state.aggressive = entity.isAggressive();
		state.blockTicks = entity.blockTicks;
		state.motionSquash = entity.motion.squash(partialTicks);
		state.motionPitch = entity.motion.pitch(partialTicks);
		state.motionRoll = entity.motion.roll(partialTicks);
		state.motionArms = entity.motion.arms(partialTicks);
		state.happyTicks = entity.happyTicks;
		state.celebrateTicks = entity.celebrateTicks;
		state.airborne = !entity.onGround() && !entity.isInWater() && !entity.isMountedOnOwner();
		state.lowHealth = entity.getHealth() < entity.getMaxHealth() * 0.3F;
		state.sleepy = entity.isOrderedToSit() && entity.level().isDarkOutside();
		resolver.updateForTopItem(state.flowerState, state.flowerHead, ItemDisplayContext.FIXED, entity.level(), entity, entity.getId());
		resolver.updateForTopItem(state.chestState, entity.hasChest() ? new ItemStack(Items.CHEST) : ItemStack.EMPTY, ItemDisplayContext.FIXED, entity.level(), entity, entity.getId());

		// Llama real (modelo de fuego con la textura animada vanilla) sobre la cabeza de las maderas del Nether encendidas
		ItemStack flame = ItemStack.EMPTY;
		if (entity.isLit() && entity.getBlockmateType().isNetherWood()) {
			flame = new ItemStack(Items.STICK);
			flame.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("blockmates", entity.getBlockmateType() == BlockmateType.WARPED ? "flame_soul" : "flame_fire"));
		}
		resolver.updateForTopItem(state.fireState, flame, ItemDisplayContext.FIXED, entity.level(), entity, entity.getId());

		state.carrySlot = entity.getCarrySlot();
		state.carryFlight = entity.getCarryFlight();
		state.isFallFlying = state.carryFlight == BlockmateEntity.FLIGHT_ELYTRA;
		state.flightSpeed = 0.0F;
		state.ownerWalkAmount = 0.0F;
		state.ownerVertical = 0.0F;
		state.ownerAirborne = false;
		if (entity.isMountedOnOwner() && entity.getOwner() instanceof Player player) {
			double dx = player.getX() - player.xo;
			double dy = player.getY() - player.yo;
			double dz = player.getZ() - player.zo;
			state.flightSpeed = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
			state.ownerVertical = (float) dy;
			state.ownerWalkPos = player.walkAnimation.position(partialTicks);
			state.ownerWalkAmount = Math.min(1.0F, player.walkAnimation.speed(partialTicks));
			state.ownerAirborne = !player.onGround() && state.carryFlight == BlockmateEntity.FLIGHT_NONE && !player.isInWater();
		}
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
