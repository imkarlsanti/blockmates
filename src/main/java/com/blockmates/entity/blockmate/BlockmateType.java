package com.blockmates.entity.blockmate;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;

/**
 * Representa las variantes/tipos de Blockmate con sus estadísticas, texturas, sonidos y alimentos.
 */
public enum BlockmateType {
	GRASS("grass", 12.0F, 2.0F, 0.28F, 0.0F, SoundTypeCategory.GRASS),
	OAK_LOG("oak_log", 15.0F, 2.5F, 0.26F, 1.0F, SoundTypeCategory.WOOD),
	BIRCH_LOG("birch_log", 15.0F, 2.5F, 0.26F, 1.0F, SoundTypeCategory.WOOD),
	SPRUCE_LOG("spruce_log", 15.0F, 2.5F, 0.26F, 1.0F, SoundTypeCategory.WOOD),
	JUNGLE_LOG("jungle_log", 15.0F, 2.5F, 0.26F, 1.0F, SoundTypeCategory.WOOD),
	ACACIA_LOG("acacia_log", 15.0F, 2.5F, 0.26F, 1.0F, SoundTypeCategory.WOOD),
	DARK_OAK_LOG("dark_oak_log", 15.0F, 2.5F, 0.26F, 1.0F, SoundTypeCategory.WOOD),
	CHERRY_LOG("cherry_log", 15.0F, 2.5F, 0.26F, 1.0F, SoundTypeCategory.WOOD),
	MANGROVE_LOG("mangrove_log", 15.0F, 2.5F, 0.26F, 1.0F, SoundTypeCategory.WOOD),
	CRIMSON("crimson", 15.0F, 2.5F, 0.26F, 1.0F, SoundTypeCategory.WOOD),
	WARPED("warped", 15.0F, 2.5F, 0.26F, 1.0F, SoundTypeCategory.WOOD),
	STONE("stone", 18.0F, 3.0F, 0.25F, 2.0F, SoundTypeCategory.STONE),
	COPPER("copper", 22.0F, 3.5F, 0.29F, 3.0F, SoundTypeCategory.COPPER),
	IRON("iron", 24.0F, 4.0F, 0.25F, 4.0F, SoundTypeCategory.METAL),
	GOLD("gold", 16.0F, 5.0F, 0.32F, 2.0F, SoundTypeCategory.METAL),
	DIAMOND("diamond", 32.0F, 6.0F, 0.28F, 6.0F, SoundTypeCategory.GLASS),
	NETHERITE("netherite", 45.0F, 8.0F, 0.26F, 8.0F, SoundTypeCategory.METAL),
	OBSIDIAN("obsidian", 50.0F, 5.0F, 0.22F, 10.0F, SoundTypeCategory.STONE),
	GLOWSTONE("glowstone", 16.0F, 3.0F, 0.30F, 1.0F, SoundTypeCategory.GLASS),
	LAPIS("lapis", 22.0F, 3.5F, 0.27F, 2.0F, SoundTypeCategory.STONE),
	EMERALD("emerald", 26.0F, 4.5F, 0.27F, 3.0F, SoundTypeCategory.GLASS),
	SLIME("slime", 18.0F, 2.5F, 0.27F, 1.0F, SoundTypeCategory.SLIME),
	SCULK("sculk", 32.0F, 5.5F, 0.27F, 5.0F, SoundTypeCategory.SCULK);

	public enum SoundTypeCategory {
		GRASS(SoundEvents.GRASS_HIT, SoundEvents.GRASS_BREAK, SoundEvents.GRASS_STEP),
		WOOD(SoundEvents.WOOD_HIT, SoundEvents.WOOD_BREAK, SoundEvents.WOOD_STEP),
		STONE(SoundEvents.STONE_HIT, SoundEvents.STONE_BREAK, SoundEvents.STONE_STEP),
		METAL(SoundEvents.METAL_HIT, SoundEvents.METAL_BREAK, SoundEvents.METAL_STEP),
		COPPER(SoundEvents.COPPER_HIT, SoundEvents.COPPER_BREAK, SoundEvents.COPPER_STEP),
		GLASS(SoundEvents.GLASS_HIT, SoundEvents.GLASS_BREAK, SoundEvents.GLASS_STEP),
		SLIME(SoundEvents.SLIME_BLOCK_HIT, SoundEvents.SLIME_BLOCK_BREAK, SoundEvents.SLIME_BLOCK_STEP),
		SCULK(SoundEvents.SCULK_BLOCK_HIT, SoundEvents.SCULK_BLOCK_BREAK, SoundEvents.SCULK_BLOCK_STEP);

		private final SoundEvent hit;
		private final SoundEvent breakSound;
		private final SoundEvent step;

		SoundTypeCategory(SoundEvent hit, SoundEvent breakSound, SoundEvent step) {
			this.hit = hit;
			this.breakSound = breakSound;
			this.step = step;
		}

		public SoundEvent getHit() {
			return hit;
		}

		public SoundEvent getBreakSound() {
			return breakSound;
		}

		public SoundEvent getStep() {
			return step;
		}
	}

	private static final Map<String, BlockmateType> BY_NAME = new HashMap<>();

	static {
		for (BlockmateType type : values()) {
			BY_NAME.put(type.name, type);
		}
	}

	private final String name;
	private final float maxHealth;
	private final float attackDamage;
	private final float movementSpeed;
	private final float armor;
	private final SoundTypeCategory soundCategory;
	private final Identifier texture;

	BlockmateType(String name, float maxHealth, float attackDamage, float movementSpeed, float armor, SoundTypeCategory soundCategory) {
		this.name = name;
		this.maxHealth = maxHealth;
		this.attackDamage = attackDamage;
		this.movementSpeed = movementSpeed;
		this.armor = armor;
		this.soundCategory = soundCategory;
		this.texture = Identifier.fromNamespaceAndPath("blockmates", "textures/entity/blockmate/blockmate_" + name + ".png");
	}

	public String getName() {
		return name;
	}

	public float getMaxHealth() {
		return maxHealth;
	}

	public float getAttackDamage() {
		return attackDamage;
	}

	public float getMovementSpeed() {
		return movementSpeed;
	}

	public float getArmor() {
		return armor;
	}

	public Identifier getTexture() {
		return texture;
	}

	public Identifier getTexture(int oxidationLevel) {
		if (this == COPPER) {
			int stage = Math.max(0, Math.min(3, oxidationLevel));
			return Identifier.fromNamespaceAndPath("blockmates", "textures/entity/blockmate/blockmate_copper_" + stage + ".png");
		}
		return texture;
	}

	public SoundEvent getHurtSound() {
		return soundCategory.getHit();
	}

	public SoundEvent getDeathSound() {
		return soundCategory.getBreakSound();
	}

	public SoundEvent getStepSound() {
		return soundCategory.getStep();
	}

	public Component getDisplayName() {
		return Component.translatable("blockmates.type." + name);
	}

	public boolean isWood() {
		return this == OAK_LOG || this == BIRCH_LOG || this == SPRUCE_LOG ||
				this == JUNGLE_LOG || this == ACACIA_LOG || this == DARK_OAK_LOG ||
				this == CHERRY_LOG || this == MANGROVE_LOG || this == CRIMSON || this == WARPED;
	}

	public boolean isNetherWood() {
		return this == CRIMSON || this == WARPED;
	}

	public static boolean isFlower(ItemStack stack) {
		return stack.getItem() instanceof net.minecraft.world.item.BlockItem bi && bi.getBlock().defaultBlockState().is(net.minecraft.tags.BlockTags.FLOWERS);
	}

	public boolean isTamingItem(ItemStack stack) {
		// Todo lo que un Blockmate acepta como comida también sirve para domesticarlo; si no, el ítem caería
		// en la lógica de alimentación de animales de vanilla (partículas verdes y sin efecto).
		return isFood(stack);
	}

	public boolean isFood(ItemStack stack) {
		if (isWood()) {
			return stack.is(ItemTags.LOGS) || stack.is(ItemTags.PLANKS) || stack.is(ItemTags.SAPLINGS) || stack.is(Items.STICK);
		}

		return switch (this) {
			case GRASS -> stack.is(Items.GRASS_BLOCK) || stack.is(Items.DIRT) || stack.is(Items.COARSE_DIRT) || stack.is(Items.WHEAT_SEEDS) || isFlower(stack);
			case STONE -> stack.is(Items.COBBLESTONE) || stack.is(Items.STONE) || stack.is(Items.DEEPSLATE);
			case COPPER -> stack.is(Items.COPPER_INGOT) || stack.is(Items.RAW_COPPER) || stack.is(Items.RAW_COPPER_BLOCK) || Items.COPPER_BLOCK.asList().contains(stack.getItem());
			case IRON -> stack.is(Items.IRON_INGOT) || stack.is(Items.RAW_IRON) || stack.is(Items.IRON_NUGGET) || stack.is(Items.IRON_BLOCK);
			case GOLD -> stack.is(Items.GOLD_INGOT) || stack.is(Items.RAW_GOLD) || stack.is(Items.GOLD_NUGGET) || stack.is(Items.GOLD_BLOCK);
			case DIAMOND -> stack.is(Items.DIAMOND) || stack.is(Items.DIAMOND_BLOCK);
			case NETHERITE -> stack.is(Items.NETHERITE_INGOT) || stack.is(Items.NETHERITE_SCRAP);
			case OBSIDIAN -> stack.is(Items.OBSIDIAN) || stack.is(Items.CRYING_OBSIDIAN);
			case GLOWSTONE -> stack.is(Items.GLOWSTONE_DUST) || stack.is(Items.GLOWSTONE);
			case LAPIS -> stack.is(Items.LAPIS_LAZULI) || stack.is(Items.LAPIS_BLOCK);
			case EMERALD -> stack.is(Items.EMERALD) || stack.is(Items.EMERALD_BLOCK);
			case SLIME -> stack.is(Items.SLIME_BALL) || stack.is(Items.SLIME_BLOCK) || stack.is(Items.HONEYCOMB) || stack.is(Items.HONEY_BLOCK) || stack.is(Items.HONEY_BOTTLE);
			case SCULK -> stack.is(Items.SCULK) || stack.is(Items.ECHO_SHARD) || stack.is(Items.SCULK_CATALYST);
			default -> false;
		};
	}

	public static BlockmateType fromName(String name) {
		BlockmateType type = BY_NAME.get(name);
		return type != null ? type : GRASS;
	}
}
