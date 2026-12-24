package com.blockmates.item;

import com.blockmates.Blockmates;
import com.blockmates.entity.blockmate.BlockmateEntity;
import com.blockmates.entity.blockmate.BlockmateType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

public class BlockmateItem extends Item {

	public BlockmateItem(Properties properties) {
		super(properties);
	}

	public static ItemStack createWithData(BlockmateType type, int level) {
		ItemStack stack = new ItemStack(Blockmates.BLOCKMATE_ITEM);
		CompoundTag tag = new CompoundTag();
		CompoundTag data = new CompoundTag();
		data.putString("BlockmateType", type.getName());
		data.putInt("BlockmateLevel", level);
		data.putInt("BlockmateXP", 0);
		tag.put("BlockmateData", data);
		CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
		refreshModel(stack);
		return stack;
	}

	/**
	 * Sincroniza el modelo del ítem (items/blockmate.json) con el tipo guardado en los datos del Blockmate.
	 */
	public static void refreshModel(ItemStack stack) {
		CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
		String type = customData != null
				? customData.copyTag().getCompoundOrEmpty("BlockmateData").getStringOr("BlockmateType", "grass")
				: "grass";
		stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(type), List.of()));
	}

	public static ItemStack createFromBlockmate(BlockmateEntity blockmate, boolean collapsed) {
		ItemStack stack = new ItemStack(Blockmates.BLOCKMATE_ITEM);
		CompoundTag tag = new CompoundTag();
		CompoundTag entityTag = new CompoundTag();
		blockmate.writeToItemCompound(entityTag);
		if (blockmate.getOwnerReference() != null) {
			entityTag.putString("Owner", blockmate.getOwnerReference().getUUID().toString());
		}
		if (collapsed) {
			entityTag.putBoolean("Collapsed", true);
			entityTag.putFloat("Health", 1.0F);
		} else {
			entityTag.putFloat("Health", blockmate.getHealth());
		}
		if (blockmate.hasCustomName() && blockmate.getCustomName() != null) {
			entityTag.putString("CustomName", blockmate.getCustomName().getString());
		}

		tag.put("BlockmateData", entityTag);
		CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
		refreshModel(stack);
		return stack;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}

		ItemStack stack = context.getItemInHand();
		BlockPos clickedPos = context.getClickedPos();
		Player player = context.getPlayer();

		// Despertar un Bloque Mineral Puro en el mundo (estilo Gólem de Hierro)
		BlockState clickedState = level.getBlockState(clickedPos);
		BlockmateType mineralAwakening = getMineralFromBlockState(clickedState);
		if (mineralAwakening != null) {
			level.removeBlock(clickedPos, false);
			BlockmateEntity awakened = new BlockmateEntity(Blockmates.BLOCKMATE, level);
			awakened.setPos(clickedPos.getX() + 0.5D, clickedPos.getY(), clickedPos.getZ() + 0.5D);

			CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
			CompoundTag t = cd != null ? cd.copyTag() : null;
			if (t != null && t.contains("BlockmateData")) {
				CompoundTag d = t.getCompoundOrEmpty("BlockmateData");
				awakened.readFromItemCompound(d);
			}
			awakened.setBlockmateType(mineralAwakening);
			awakened.setHealth(awakened.getMaxHealth());
			if (player != null) {
				awakened.tame(player);
				player.sendOverlayMessage(Component.translatable("blockmates.msg.awakened", mineralAwakening.getDisplayName()));
			}
			level.addFreshEntity(awakened);
			level.playSound(null, clickedPos, SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
			if (level instanceof ServerLevel sl) {
				sl.sendParticles(ParticleTypes.EXPLOSION, clickedPos.getX() + 0.5D, clickedPos.getY() + 0.5D, clickedPos.getZ() + 0.5D, 1, 0.0D, 0.0D, 0.0D, 0.0D);
			}
			if (player == null || !player.getAbilities().instabuild) {
				stack.shrink(1);
			}
			return InteractionResult.CONSUME;
		}

		Direction face = context.getClickedFace();
		BlockPos spawnPos = clickedPos.relative(face);

		BlockmateEntity blockmate = new BlockmateEntity(Blockmates.BLOCKMATE, level);
		blockmate.setPos(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D);

		CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
		CompoundTag tag = customData != null ? customData.copyTag() : null;
		if (tag != null && tag.contains("BlockmateData")) {
			CompoundTag entityTag = tag.getCompoundOrEmpty("BlockmateData");
			blockmate.readFromItemCompound(entityTag);
			if (entityTag.contains("CustomName")) {
				blockmate.setCustomName(Component.literal(entityTag.getStringOr("CustomName", "")));
			}
			if (entityTag.contains("Owner")) {
				try {
					UUID uuid = UUID.fromString(entityTag.getStringOr("Owner", ""));
					blockmate.setOwnerReference(EntityReference.of(uuid));
					blockmate.setTame(true, false);
				} catch (Exception ignored) {}
			}
			if (entityTag.getBooleanOr("Collapsed", false)) {
				blockmate.setHealth(Math.min(10.0F, blockmate.getMaxHealth() * 0.25F));
				if (level instanceof ServerLevel sl) {
					sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, blockmate.getX(), blockmate.getY() + 0.5D, blockmate.getZ(), 25, 0.4D, 0.4D, 0.4D, 0.1D);
				}
				level.playSound(null, spawnPos, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8F, 1.2F);
			} else {
				blockmate.setHealth(entityTag.contains("Health") ? entityTag.getFloatOr("Health", 1.0F) : blockmate.getMaxHealth());
			}
			// Los ítems creados desde la pestaña creativa o por recetas no traen dueño: quien lo suelta pasa a ser su dueño
			if (!entityTag.contains("Owner") && player != null) {
				blockmate.tame(player);
			}
		} else if (player != null) {
			blockmate.tame(player);
		}

		level.addFreshEntity(blockmate);
		level.playSound(null, spawnPos, SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.PLAYERS, 1.0F, 1.0F);

		if (level instanceof ServerLevel sl) {
			sl.sendParticles(ParticleTypes.POOF, blockmate.getX(), blockmate.getY() + 0.5D, blockmate.getZ(), 10, 0.2D, 0.2D, 0.2D, 0.05D);
		}

		if (player == null || !player.getAbilities().instabuild) {
			stack.shrink(1);
		}

		return InteractionResult.CONSUME;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
		CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
		CompoundTag tag = customData != null ? customData.copyTag() : null;
		if (tag != null && tag.contains("BlockmateData")) {
			CompoundTag data = tag.getCompoundOrEmpty("BlockmateData");
			String typeName = data.getStringOr("BlockmateType", "grass");
			BlockmateType type = BlockmateType.fromName(typeName);
			int lvl = data.getIntOr("BlockmateLevel", 1);
			int xp = data.getIntOr("BlockmateXP", 0);
			boolean collapsed = data.getBooleanOr("Collapsed", false);

			if (collapsed) {
				tooltip.accept(Component.translatable("blockmates.item.collapsed").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
				tooltip.accept(Component.translatable("blockmates.item.vault").withStyle(ChatFormatting.GOLD));
				if (data.contains("BlockmateInventory")) {
					ListTag list = data.getListOrEmpty("BlockmateInventory");
					int itemsInside = 0;
					for (int i = 0; i < list.size(); i++) {
						if (list.getCompoundOrEmpty(i).getByteOr("Slot", (byte) 0) >= 2) itemsInside++;
					}
					if (itemsInside > 0) {
						tooltip.accept(Component.translatable("blockmates.item.loot", itemsInside).withStyle(ChatFormatting.YELLOW));
					}
				}
				tooltip.accept(Component.translatable("blockmates.item.wake").withStyle(ChatFormatting.GRAY));
			}

			tooltip.accept(Component.translatable("blockmates.item.type", type.getDisplayName()).withStyle(ChatFormatting.GOLD));
			tooltip.accept(Component.translatable("blockmates.item.level", lvl, xp).withStyle(ChatFormatting.GREEN));

			if (data.getBooleanOr("HasChest", false)) {
				tooltip.accept(Component.translatable("blockmates.item.backpack").withStyle(ChatFormatting.AQUA));
			}
			if (data.getBooleanOr("IsWaxed", false)) {
				tooltip.accept(Component.translatable("blockmates.item.waxed").withStyle(ChatFormatting.YELLOW));
			}
			if (!data.getStringOr("FlowerHead", "").isEmpty()) {
				tooltip.accept(Component.translatable("blockmates.item.flower").withStyle(ChatFormatting.LIGHT_PURPLE));
			}
		} else {
			tooltip.accept(Component.translatable("blockmates.item.release").withStyle(ChatFormatting.GRAY));
		}
	}

	private static BlockmateType getMineralFromBlockState(BlockState state) {
		if (state.is(Blocks.IRON_BLOCK)) return BlockmateType.IRON;
		if (state.is(Blocks.GOLD_BLOCK)) return BlockmateType.GOLD;
		if (state.is(Blocks.DIAMOND_BLOCK)) return BlockmateType.DIAMOND;
		if (state.is(Blocks.OBSIDIAN) || state.is(Blocks.CRYING_OBSIDIAN)) return BlockmateType.OBSIDIAN;
		if (state.is(Blocks.GLOWSTONE)) return BlockmateType.GLOWSTONE;
		if (state.is(Blocks.EMERALD_BLOCK)) return BlockmateType.EMERALD;
		if (state.is(Blocks.LAPIS_BLOCK)) return BlockmateType.LAPIS;
		if (state.is(Blocks.RAW_COPPER_BLOCK) || Blocks.COPPER_BLOCK.asList().contains(state.getBlock())) return BlockmateType.COPPER;
		return null;
	}
}
