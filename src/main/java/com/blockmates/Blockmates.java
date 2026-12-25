package com.blockmates;

import com.blockmates.entity.blockmate.BlockmateEntity;
import com.blockmates.entity.blockmate.BlockmateType;
import com.blockmates.inventory.BlockmateMenu;
import com.blockmates.item.BlockmateItem;
import com.blockmates.item.BlockmateWhistleItem;
import com.blockmates.network.OpenBlockmateMenuPayload;
import com.blockmates.recipe.BlockmateCraftingRecipe;
import com.blockmates.recipe.BlockmateSmithingRecipe;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Blockmates implements ModInitializer {

	public static final String MODID = "blockmates";
	public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

	public static final ResourceKey<EntityType<?>> BLOCKMATE_KEY = ResourceKey.create(
			Registries.ENTITY_TYPE,
			Identifier.fromNamespaceAndPath(MODID, "blockmate")
	);

	public static final EntityType<BlockmateEntity> BLOCKMATE = Registry.register(
			BuiltInRegistries.ENTITY_TYPE,
			BLOCKMATE_KEY,
			EntityType.Builder.of(BlockmateEntity::new, MobCategory.CREATURE)
					.sized(0.7F, 0.875F)
					.clientTrackingRange(8)
					.build(BLOCKMATE_KEY)
	);

	public static final MenuType<BlockmateMenu> BLOCKMATE_MENU = Registry.register(
			BuiltInRegistries.MENU,
			Identifier.fromNamespaceAndPath(MODID, "blockmate_menu"),
			new MenuType<>(BlockmateMenu::new, FeatureFlagSet.of())
	);

	public static final SoundEvent BLOCKMATE_WHISTLE_SOUND = Registry.register(
			BuiltInRegistries.SOUND_EVENT,
			Identifier.fromNamespaceAndPath(MODID, "blockmate_whistle"),
			SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(MODID, "blockmate_whistle"))
	);

	public static final ResourceKey<Item> BLOCKMATE_ITEM_KEY = ResourceKey.create(
			Registries.ITEM,
			Identifier.fromNamespaceAndPath(MODID, "blockmate")
	);

	public static final Item BLOCKMATE_ITEM = Registry.register(
			BuiltInRegistries.ITEM,
			BLOCKMATE_ITEM_KEY,
			new BlockmateItem(new Item.Properties().setId(BLOCKMATE_ITEM_KEY).stacksTo(1).fireResistant())
	);

	public static final ResourceKey<Item> BLOCKMATE_SPAWN_EGG_KEY = ResourceKey.create(
			Registries.ITEM,
			Identifier.fromNamespaceAndPath(MODID, "blockmate_spawn_egg")
	);

	public static final Item BLOCKMATE_SPAWN_EGG = Registry.register(
			BuiltInRegistries.ITEM,
			BLOCKMATE_SPAWN_EGG_KEY,
			new SpawnEggItem(new Item.Properties().setId(BLOCKMATE_SPAWN_EGG_KEY).spawnEgg(BLOCKMATE))
	);

	public static final ResourceKey<Item> BLOCKMATE_WHISTLE_KEY = ResourceKey.create(
			Registries.ITEM,
			Identifier.fromNamespaceAndPath(MODID, "blockmate_whistle")
	);

	public static final Item BLOCKMATE_WHISTLE = Registry.register(
			BuiltInRegistries.ITEM,
			BLOCKMATE_WHISTLE_KEY,
			new BlockmateWhistleItem(new Item.Properties().setId(BLOCKMATE_WHISTLE_KEY).stacksTo(1))
	);

	public static final RecipeSerializer<BlockmateCraftingRecipe> CRAFTING_SERIALIZER = Registry.register(
			BuiltInRegistries.RECIPE_SERIALIZER,
			Identifier.fromNamespaceAndPath(MODID, "crafting"),
			BlockmateCraftingRecipe.SERIALIZER
	);

	public static final RecipeSerializer<BlockmateSmithingRecipe> SMITHING_SERIALIZER = Registry.register(
			BuiltInRegistries.RECIPE_SERIALIZER,
			Identifier.fromNamespaceAndPath(MODID, "netherite_smithing"),
			BlockmateSmithingRecipe.SERIALIZER
	);

	@Override
	public void onInitialize() {
		LOGGER.info("Initializing Blockmates for Fabric 0.20.1 / Minecraft 26.3");

		FabricDefaultAttributeRegistry.register(BLOCKMATE, BlockmateEntity.createBlockmateAttributes());

		// Los truenos asustan a los Blockmates cercanos (se esconden detrás de su dueño)
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof LightningBolt) {
				BlockmateEntity.onLightning(level, entity.position());
			}
		});

		// Spawn placements y biomas naturales para Blockmates Orgánicos
		SpawnPlacements.register(BLOCKMATE, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockmateEntity::checkMobSpawnRules);

		// Pesos similares a los de otros animales pasivos (vaca 8, oveja 12) para no desplazarlos.
		BiomeModifications.addSpawn(
				BiomeSelectors.foundInOverworld(),
				MobCategory.CREATURE,
				BLOCKMATE,
				8, 1, 2
		);
		BiomeModifications.addSpawn(
				BiomeSelectors.includeByKey(Biomes.CRIMSON_FOREST, Biomes.WARPED_FOREST),
				MobCategory.CREATURE,
				BLOCKMATE,
				6, 1, 2
		);

		// Creative tab entries: un Blockmate en forma de ítem por cada tipo
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(entries -> {
			entries.accept(BLOCKMATE_SPAWN_EGG);
			for (BlockmateType type : BlockmateType.values()) {
				entries.accept(BlockmateItem.createWithData(type, 1));
			}
		});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> entries.accept(BLOCKMATE_WHISTLE));

		// Tecla del menú (cliente -> servidor)
		PayloadTypeRegistry.serverboundPlay().register(OpenBlockmateMenuPayload.TYPE, OpenBlockmateMenuPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(OpenBlockmateMenuPayload.TYPE,
				(payload, context) -> OpenBlockmateMenuPayload.handle(payload, context.player()));

		// Si su dueño cruza un portal con él en la cabeza o en el hombro, viaja con él
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) -> {
			for (BlockmateEntity blockmate : origin.getEntities(EntityTypeTest.forClass(BlockmateEntity.class), b -> b.isCarriedBy(player))) {
				blockmate.followCarrierTo(player, destination);
			}
		});
	}
}
