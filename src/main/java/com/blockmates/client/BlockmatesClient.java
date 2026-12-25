package com.blockmates.client;

import com.blockmates.Blockmates;
import com.blockmates.client.gui.BlockmateMenuScreen;
import com.blockmates.client.gui.BlockmateScreen;
import com.blockmates.client.renderer.entity.BlockmateRenderer;
import com.blockmates.client.renderer.entity.model.BlockmateModel;
import com.blockmates.entity.blockmate.BlockmateEntity;
import com.blockmates.network.OpenBlockmateMenuPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import com.blockmates.client.renderer.entity.layer.BlockmateWornLayer;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public class BlockmatesClient implements ClientModInitializer {
	private static KeyMapping menuKey;

	/** La tecla del menú del Blockmate (B por defecto); null hasta que se registra. */
	public static KeyMapping menuKey() {
		return menuKey;
	}

	private static void openMenu(Minecraft client) {
		if (client.player == null || client.level == null || client.gui.screen() != null
				|| !ClientPlayNetworking.canSend(OpenBlockmateMenuPayload.TYPE)) {
			return;
		}
		int target = client.crosshairPickEntity instanceof BlockmateEntity blockmate && blockmate.isOwnedBy(client.player)
				? blockmate.getId() : -1;
		ClientPlayNetworking.send(new OpenBlockmateMenuPayload(target));
	}

	@Override
	public void onInitializeClient() {
		Blockmates.LOGGER.info("Initializing Blockmates Client for Fabric 0.20.1 / Minecraft 26.3");

		ModelLayerRegistry.registerModelLayer(BlockmateModel.LAYER_LOCATION, BlockmateModel::createBodyLayer);
		EntityRendererRegistry.register(Blockmates.BLOCKMATE, BlockmateRenderer::new);

		MenuScreens.register(Blockmates.BLOCKMATE_MENU, BlockmateScreen::new);
		MenuScreens.register(Blockmates.BLOCKMATE_ACTION_MENU, BlockmateMenuScreen::new);

		// Tecla del menú del Blockmate (B): el que miras, o el más cercano tuyo (primero el que llevas encima)
		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("blockmates", "main"));
		menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.blockmates.menu", InputConstants.KEY_B, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			BlockmateCarried.tick(client.level);
			while (menuKey.consumeClick()) {
				openMenu(client);
			}
		});

		// Blockmate "puesto" en la cabeza del jugador (también visible en el inventario)
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer<?> avatarRenderer) {
				@SuppressWarnings("unchecked")
				RenderLayerParent<AvatarRenderState, PlayerModel> parent = (RenderLayerParent<AvatarRenderState, PlayerModel>) avatarRenderer;
				helper.register(new BlockmateWornLayer(parent, context));
			}
		});
	}
}
