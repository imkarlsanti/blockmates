package com.blockmates.recipe;

import com.mojang.serialization.MapCodec;
import com.blockmates.Blockmates;
import com.blockmates.entity.blockmate.BlockmateType;
import com.blockmates.item.BlockmateItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

public class BlockmateCraftingRecipe extends CustomRecipe {

	public static final MapCodec<BlockmateCraftingRecipe> CODEC = MapCodec.unit(BlockmateCraftingRecipe::new);
	public static final StreamCodec<RegistryFriendlyByteBuf, BlockmateCraftingRecipe> STREAM_CODEC = StreamCodec.unit(new BlockmateCraftingRecipe());
	public static final RecipeSerializer<BlockmateCraftingRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

	public BlockmateCraftingRecipe() {
		super();
	}

	@Override
	public boolean matches(CraftingInput input, Level level) {
		List<ItemStack> items = getNonEmptyItems(input);

		// Caso 1: Despertar un Bloque Puro Mineral con un Blockmate existente / básico (2 ítems)
		if (items.size() == 2) {
			ItemStack blockmateStack = ItemStack.EMPTY;
			ItemStack compactBlockStack = ItemStack.EMPTY;

			for (ItemStack s : items) {
				if (s.is(Blockmates.BLOCKMATE_ITEM)) {
					blockmateStack = s;
				} else if (getMineralTypeFromBlock(s) != null) {
					compactBlockStack = s;
				}
			}
			return !blockmateStack.isEmpty() && !compactBlockStack.isEmpty();
		}

		// Caso 2: Crafteo de Blockmate Orgánico / Natural Nivel 1 (3 ítems)
		if (items.size() == 3) {
			return getOrganicTargetType(items) != null;
		}

		return false;
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		List<ItemStack> items = getNonEmptyItems(input);

		// Despertar Mineral
		if (items.size() == 2) {
			ItemStack baseBlockmate = ItemStack.EMPTY;
			BlockmateType targetMineral = null;

			for (ItemStack s : items) {
				if (s.is(Blockmates.BLOCKMATE_ITEM)) {
					baseBlockmate = s;
				} else {
					targetMineral = getMineralTypeFromBlock(s);
				}
			}

			if (!baseBlockmate.isEmpty() && targetMineral != null) {
				ItemStack result = baseBlockmate.copy();
				result.setCount(1);
				CustomData customData = result.get(DataComponents.CUSTOM_DATA);
				CompoundTag tag = customData != null ? customData.copyTag() : new CompoundTag();
				CompoundTag data = tag.getCompoundOrEmpty("BlockmateData");
				data.putString("BlockmateType", targetMineral.getName());
				int currentXp = data.getIntOr("BlockmateXP", 0);
				data.putInt("BlockmateXP", currentXp + 50);
				tag.put("BlockmateData", data);
				CustomData.set(DataComponents.CUSTOM_DATA, result, tag);
				BlockmateItem.refreshModel(result);
				return result;
			}
		}

		// Crafteo Orgánico Nivel 1
		if (items.size() == 3) {
			BlockmateType organicType = getOrganicTargetType(items);
			if (organicType != null) {
				return BlockmateItem.createWithData(organicType, 1);
			}
		}

		return ItemStack.EMPTY;
	}

	private List<ItemStack> getNonEmptyItems(CraftingInput input) {
		List<ItemStack> list = new ArrayList<>();
		for (int i = 0; i < input.size(); i++) {
			ItemStack s = input.getItem(i);
			if (!s.isEmpty()) {
				list.add(s);
			}
		}
		return list;
	}

	private BlockmateType getMineralTypeFromBlock(ItemStack stack) {
		if (stack.is(Items.IRON_BLOCK)) return BlockmateType.IRON;
		if (stack.is(Items.GOLD_BLOCK)) return BlockmateType.GOLD;
		if (stack.is(Items.DIAMOND_BLOCK)) return BlockmateType.DIAMOND;
		if (stack.is(Items.RAW_COPPER_BLOCK) || Items.COPPER_BLOCK.asList().contains(stack.getItem())) return BlockmateType.COPPER;
		if (stack.is(Items.OBSIDIAN) || stack.is(Items.CRYING_OBSIDIAN)) return BlockmateType.OBSIDIAN;
		if (stack.is(Items.GLOWSTONE)) return BlockmateType.GLOWSTONE;
		if (stack.is(Items.EMERALD_BLOCK)) return BlockmateType.EMERALD;
		if (stack.is(Items.LAPIS_BLOCK)) return BlockmateType.LAPIS;
		return null;
	}

	private BlockmateType getOrganicTargetType(List<ItemStack> items) {
		boolean hasSeeds = false;
		ItemStack mainMat = ItemStack.EMPTY;
		ItemStack secondaryMat = ItemStack.EMPTY;

		for (ItemStack s : items) {
			if (s.is(Items.WHEAT_SEEDS)) {
				hasSeeds = true;
			} else if (mainMat.isEmpty()) {
				mainMat = s;
			} else {
				secondaryMat = s;
			}
		}

		if (!hasSeeds || mainMat.isEmpty() || secondaryMat.isEmpty()) {
			return null;
		}

		// Tierra / Césped
		if ((isDirtOrGrass(mainMat) && BlockmateType.isFlower(secondaryMat)) ||
				(isDirtOrGrass(secondaryMat) && BlockmateType.isFlower(mainMat))) {
			return BlockmateType.GRASS;
		}

		// Madera
		if ((mainMat.is(ItemTags.LOGS) && secondaryMat.is(ItemTags.SAPLINGS)) ||
				(secondaryMat.is(ItemTags.LOGS) && mainMat.is(ItemTags.SAPLINGS))) {
			ItemStack logStack = mainMat.is(ItemTags.LOGS) ? mainMat : secondaryMat;
			if (logStack.is(Items.BIRCH_LOG)) return BlockmateType.BIRCH_LOG;
			if (logStack.is(Items.ACACIA_LOG)) return BlockmateType.ACACIA_LOG;
			if (logStack.is(Items.SPRUCE_LOG)) return BlockmateType.SPRUCE_LOG;
			if (logStack.is(Items.JUNGLE_LOG)) return BlockmateType.JUNGLE_LOG;
			if (logStack.is(Items.DARK_OAK_LOG)) return BlockmateType.DARK_OAK_LOG;
			if (logStack.is(Items.MANGROVE_LOG)) return BlockmateType.MANGROVE_LOG;
			if (logStack.is(Items.CHERRY_LOG)) return BlockmateType.CHERRY_LOG;
			if (logStack.is(Items.CRIMSON_STEM)) return BlockmateType.CRIMSON;
			if (logStack.is(Items.WARPED_STEM)) return BlockmateType.WARPED;
			return BlockmateType.OAK_LOG;
		}

		// Piedra
		if ((isStoneBlock(mainMat) && isCoalItem(secondaryMat)) ||
				(isStoneBlock(secondaryMat) && isCoalItem(mainMat))) {
			return BlockmateType.STONE;
		}

		// Slime / Miel
		if ((isSlimeOrHoneyBlock(mainMat) && isSlimeOrHoneyItem(secondaryMat)) ||
				(isSlimeOrHoneyBlock(secondaryMat) && isSlimeOrHoneyItem(mainMat))) {
			return BlockmateType.SLIME;
		}

		// Sculk
		if ((isSculkBlock(mainMat) && secondaryMat.is(Items.ECHO_SHARD)) ||
				(isSculkBlock(secondaryMat) && mainMat.is(Items.ECHO_SHARD))) {
			return BlockmateType.SCULK;
		}

		return null;
	}

	private boolean isDirtOrGrass(ItemStack stack) {
		return stack.is(Items.DIRT) || stack.is(Items.GRASS_BLOCK) || stack.is(Items.COARSE_DIRT) || stack.is(Items.PODZOL);
	}

	private boolean isStoneBlock(ItemStack stack) {
		return stack.is(Items.STONE) || stack.is(Items.COBBLESTONE) || stack.is(Items.DEEPSLATE) || stack.is(Items.COBBLED_DEEPSLATE);
	}

	private boolean isCoalItem(ItemStack stack) {
		return stack.is(Items.COAL) || stack.is(Items.CHARCOAL);
	}

	private boolean isSlimeOrHoneyBlock(ItemStack stack) {
		return stack.is(Items.SLIME_BLOCK) || stack.is(Items.HONEY_BLOCK);
	}

	private boolean isSlimeOrHoneyItem(ItemStack stack) {
		return stack.is(Items.SLIME_BALL) || stack.is(Items.HONEYCOMB) || stack.is(Items.HONEY_BOTTLE);
	}

	private boolean isSculkBlock(ItemStack stack) {
		return stack.is(Items.SCULK) || stack.is(Items.SCULK_CATALYST);
	}

	@Override
	public RecipeSerializer<? extends CustomRecipe> getSerializer() {
		return SERIALIZER;
	}
}
