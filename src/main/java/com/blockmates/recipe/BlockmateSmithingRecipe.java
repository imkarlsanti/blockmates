package com.blockmates.recipe;

import com.mojang.serialization.MapCodec;
import com.blockmates.Blockmates;
import com.blockmates.entity.blockmate.BlockmateType;
import com.blockmates.item.BlockmateItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

import java.util.Optional;

public class BlockmateSmithingRecipe implements SmithingRecipe {

	public static final MapCodec<BlockmateSmithingRecipe> CODEC = MapCodec.unit(BlockmateSmithingRecipe::new);
	public static final StreamCodec<RegistryFriendlyByteBuf, BlockmateSmithingRecipe> STREAM_CODEC = StreamCodec.unit(new BlockmateSmithingRecipe());
	public static final RecipeSerializer<BlockmateSmithingRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

	public BlockmateSmithingRecipe() {}

	@Override
	public boolean matches(SmithingRecipeInput input, Level level) {
		if (!input.template().is(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE)) return false;
		if (!input.addition().is(Items.NETHERITE_INGOT)) return false;
		ItemStack base = input.base();
		if (!base.is(Blockmates.BLOCKMATE_ITEM)) return false;

		// Únicamente el Blockmate de DIAMANTE se puede mejorar a Netherite en la Mesa de Herrería
		CustomData customData = base.get(DataComponents.CUSTOM_DATA);
		if (customData != null) {
			CompoundTag tag = customData.copyTag();
			if (tag.contains("BlockmateData")) {
				CompoundTag data = tag.getCompoundOrEmpty("BlockmateData");
				String typeStr = data.getStringOr("BlockmateType", "");
				return "diamond".equalsIgnoreCase(typeStr);
			}
		}
		return false;
	}

	@Override
	public ItemStack assemble(SmithingRecipeInput input) {
		ItemStack result = input.base().copy();
		result.setCount(1);
		CustomData customData = result.get(DataComponents.CUSTOM_DATA);
		CompoundTag tag = customData != null ? customData.copyTag() : new CompoundTag();
		CompoundTag data = tag.getCompoundOrEmpty("BlockmateData");
		data.putString("BlockmateType", BlockmateType.NETHERITE.getName());
		int currentXp = data.getIntOr("BlockmateXP", 0);
		data.putInt("BlockmateXP", currentXp + 100);
		tag.put("BlockmateData", data);
		CustomData.set(DataComponents.CUSTOM_DATA, result, tag);
		BlockmateItem.refreshModel(result);
		return result;
	}

	@Override
	public Optional<Ingredient> templateIngredient() {
		return Optional.of(Ingredient.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
	}

	@Override
	public Ingredient baseIngredient() {
		return Ingredient.of(Blockmates.BLOCKMATE_ITEM);
	}

	@Override
	public Optional<Ingredient> additionIngredient() {
		return Optional.of(Ingredient.of(Items.NETHERITE_INGOT));
	}

	@Override
	public RecipeSerializer<? extends SmithingRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public PlacementInfo placementInfo() {
		return PlacementInfo.NOT_PLACEABLE;
	}

	@Override
	public boolean isSpecial() {
		return true;
	}

	@Override
	public boolean showNotification() {
		return true;
	}

	@Override
	public String group() {
		return "";
	}
}
