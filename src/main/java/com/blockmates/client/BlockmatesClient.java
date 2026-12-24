package com.blockmates.client;

import com.blockmates.Blockmates;
import com.blockmates.client.gui.BlockmateMenuScreen;
import com.blockmates.client.gui.BlockmateScreen;
import com.blockmates.client.renderer.entity.BlockmateRenderer;
import com.blockmates.client.renderer.entity.model.BlockmateModel;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import com.blockmates.client.renderer.entity.layer.BlockmateWornLayer;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

@Environment(EnvType.CLIENT)
public class BlockmatesClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		Blockmates.LOGGER.info("Initializing Blockmates Client for Fabric 0.20.1 / Minecraft 26.3");

		ModelLayerRegistry.registerModelLayer(BlockmateModel.LAYER_LOCATION, BlockmateModel::createBodyLayer);
		EntityRendererRegistry.register(Blockmates.BLOCKMATE, BlockmateRenderer::new);

		MenuScreens.register(Blockmates.BLOCKMATE_MENU, BlockmateScreen::new);
		MenuScreens.register(Blockmates.BLOCKMATE_ACTION_MENU, BlockmateMenuScreen::new);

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
