package com.blockmates.client.renderer.entity.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.blockmates.client.renderer.entity.model.BlockmateModel;
import com.blockmates.client.renderer.entity.state.BlockmateRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/**
 * Dibuja la flor de la cabeza, la llama de las maderas del Nether, la comida en sus manos y la mochila de la espalda usando los
 * modelos vanilla de sus objetos, así siempre coinciden con las texturas del juego actual.
 */
public class BlockmateAccessoryLayer extends RenderLayer<BlockmateRenderState, BlockmateModel> {

	public BlockmateAccessoryLayer(RenderLayerParent<BlockmateRenderState, BlockmateModel> parent) {
		super(parent);
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int packedLight, BlockmateRenderState state, float yRot, float xRot) {
		if (state.isInvisible) {
			return;
		}
		submitAccessories(this.getParentModel(), state, poseStack, collector, packedLight);
	}

	/**
	 * Compartido con la capa que dibuja al Blockmate puesto en la cabeza del jugador.
	 */
	public static void submitAccessories(BlockmateModel model, BlockmateRenderState state, PoseStack poseStack, SubmitNodeCollector collector, int packedLight) {
		int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);

		if (!state.flowerState.isEmpty()) {
			poseStack.pushPose();
			model.translateToHead(poseStack);
			poseStack.translate(0.0F, -0.2F, 0.0F);
			poseStack.scale(0.9F, -0.9F, -0.9F);
			state.flowerState.submit(poseStack, collector, packedLight, overlay, state.outlineColor);
			poseStack.popPose();
		}

		if (!state.fireState.isEmpty()) {
			poseStack.pushPose();
			model.translateToHead(poseStack);
			poseStack.translate(0.0F, -0.2F, 0.0F);
			poseStack.scale(0.5F, -0.5F, -0.5F);
			state.fireState.submit(poseStack, collector, 0xF000F0, overlay, state.outlineColor);
			poseStack.popPose();
		}

		if (!state.foodState.isEmpty()) {
			poseStack.pushPose();
			model.translateToMouth(poseStack);
			poseStack.scale(0.42F, -0.42F, -0.42F);
			state.foodState.submit(poseStack, collector, packedLight, overlay, state.outlineColor);
			poseStack.popPose();
		}

		if (!state.chestState.isEmpty()) {
			poseStack.pushPose();
			model.translateToBack(poseStack);
			poseStack.scale(0.9F, -0.9F, -0.9F);
			state.chestState.submit(poseStack, collector, packedLight, overlay, state.outlineColor);
			poseStack.popPose();
		}
	}
}
