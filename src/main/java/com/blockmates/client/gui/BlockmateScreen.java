package com.blockmates.client.gui;

import com.blockmates.entity.blockmate.BlockmateEntity;
import com.blockmates.entity.blockmate.BlockmateStation;
import net.minecraft.client.input.MouseButtonEvent;
import com.blockmates.inventory.BlockmateMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * GUI del Blockmate con la misma estructura que la del caballo: ranuras de arma/escudo a la izquierda,
 * su modelo en el centro (con nivel, vida y XP) y el inventario en el panel de la derecha.
 */
public class BlockmateScreen extends AbstractContainerScreen<BlockmateMenu> {

	// Caja del modelo (centro) y panel del inventario (derecha), en coordenadas de la GUI
	private static final int MODEL_X1 = 26, MODEL_Y1 = 17, MODEL_X2 = 78, MODEL_Y2 = 73;
	private static final int PANEL_X1 = 79, PANEL_Y1 = 17, PANEL_X2 = 171, PANEL_Y2 = 73;

	private static final int STATION_X = MODEL_X2 - 18, STATION_Y = MODEL_Y1 + 2;

	private static final Identifier HEART = Identifier.withDefaultNamespace("hud/heart/full");

	public BlockmateScreen(BlockmateMenu menu, Inventory playerInventory, Component title) {
		super(menu, playerInventory, title, 176, 166);
		this.inventoryLabelY = this.imageHeight - 94;
	}

	/** Hueco hundido estilo vanilla: borde oscuro arriba/izquierda, claro abajo/derecha. */
	private static void inset(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int fill) {
		graphics.fill(x1, y1, x2, y2, 0xFF373737);
		graphics.fill(x1 + 1, y1 + 1, x2, y2, 0xFFFFFFFF);
		graphics.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, fill);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		int left = this.leftPos;
		int top = this.topPos;

		// Fondo estilo contenedor vanilla, dibujado con rectángulos (no depende de ninguna textura)
		int right = left + this.imageWidth;
		int bottom = top + this.imageHeight;
		graphics.fill(left, top, right, bottom, 0xFF000000);
		graphics.fill(left + 1, top + 1, right - 2, bottom - 2, 0xFFFFFFFF);
		graphics.fill(left + 3, top + 3, right - 1, bottom - 1, 0xFF555555);
		graphics.fill(left + 3, top + 3, right - 3, bottom - 3, 0xFFC6C6C6);

		// Panel hundido del inventario (derecha) y caja negra del modelo (centro)
		inset(graphics, left + PANEL_X1, top + PANEL_Y1, left + PANEL_X2, top + PANEL_Y2, 0xFF8B8B8B);
		inset(graphics, left + MODEL_X1, top + MODEL_Y1, left + MODEL_X2, top + MODEL_Y2, 0xFF000000);

		// Marco de cada ranura
		for (Slot slot : this.menu.slots) {
			if (slot.isActive()) {
				inset(graphics, left + slot.x - 1, top + slot.y - 1, left + slot.x + 17, top + slot.y + 17, 0xFF8B8B8B);
			}
		}

		// Iconos tenues en las ranuras de equipo vacías (arma y escudo), como la silla y la armadura del caballo
		for (int i = 0; i < 2; i++) {
			Slot slot = this.menu.slots.get(i);
			if (!slot.hasItem()) {
				graphics.fakeItem(new ItemStack(i == 0 ? Items.IRON_SWORD : Items.SHIELD), left + slot.x, top + slot.y);
				graphics.fill(left + slot.x, top + slot.y, left + slot.x + 16, top + slot.y + 16, 0xB08B8B8B);
			}
		}

		Entity entity = this.minecraft != null && this.minecraft.level != null
				? this.minecraft.level.getEntity(this.menu.getBlockmateEntityId()) : null;
		if (entity instanceof LivingEntity living) {
			float scale = Mth.clamp(30.0F / Math.max(0.3F, living.getBbHeight()), 15.0F, 70.0F);
			InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, left + MODEL_X1 + 1, top + MODEL_Y1 + 1, left + MODEL_X2 - 1, top + MODEL_Y1 + 37,
					(int) scale, 0.25F, mouseX, mouseY, living);
		}

		// Icono de la estación de este tipo, arriba a la derecha de la caja del modelo
		BlockmateStation station = station();
		if (station != BlockmateStation.NONE) {
			if (overStation(mouseX, mouseY) && station != BlockmateStation.FURNACE) {
				graphics.fill(left + STATION_X - 1, top + STATION_Y - 1, left + STATION_X + 17, top + STATION_Y + 17, 0x60FFFFFF);
			}
			graphics.fakeItem(new ItemStack(station.icon()), left + STATION_X, top + STATION_Y);
		}

		// Barra de vida: pasa a amarilla y luego a roja intermitente cuando le queda poco
		int hp = this.menu.getHealth();
		int maxHp = Math.max(1, this.menu.getMaxHealth());
		float hpRatio = Mth.clamp((float) hp / maxHp, 0.0F, 1.0F);
		int barX1 = left + MODEL_X1 + 3;
		int barX2 = left + MODEL_X2 - 3;
		int hpY = top + MODEL_Y1 + 46;
		graphics.fill(barX1 - 1, hpY - 1, barX2 + 1, hpY + 5, 0xFF2B0000);
		int hpColor;
		if (hpRatio < 0.3F) {
			long time = this.minecraft != null && this.minecraft.level != null ? this.minecraft.level.getGameTime() : 0L;
			float pulse = 0.65F + 0.35F * Mth.sin(time * 0.5F);
			hpColor = 0xFF000000 | ((int) (0xE0 * pulse) << 16) | ((int) (0x20 * pulse) << 8) | (int) (0x20 * pulse);
		} else if (hpRatio < 0.6F) {
			hpColor = 0xFFE0A020;
		} else {
			hpColor = 0xFFD83030;
		}
		graphics.fill(barX1, hpY, barX1 + (int) ((barX2 - barX1) * hpRatio), hpY + 4, hpColor);

		// Barra de XP
		int xp = this.menu.getXp();
		int xpToNext = Math.max(1, this.menu.getXpToNext());
		int xpY = top + MODEL_Y1 + 52;
		graphics.fill(barX1 - 1, xpY - 1, barX2 + 1, xpY + 3, 0xFF1A1A1A);
		graphics.fill(barX1, xpY, barX1 + (int) ((barX2 - barX1) * Mth.clamp((float) xp / xpToNext, 0.0F, 1.0F)), xpY + 2, 0xFF55FF55);
	}

	private BlockmateStation station() {
		Entity entity = this.minecraft != null && this.minecraft.level != null
				? this.minecraft.level.getEntity(this.menu.getBlockmateEntityId()) : null;
		return entity instanceof BlockmateEntity blockmate ? BlockmateStation.of(blockmate.getBlockmateType()) : BlockmateStation.NONE;
	}

	private boolean overStation(double mouseX, double mouseY) {
		double x = mouseX - this.leftPos;
		double y = mouseY - this.topPos;
		return x >= STATION_X && x < STATION_X + 16 && y >= STATION_Y && y < STATION_Y + 16;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		BlockmateStation station = station();
		if (event.button() == 0 && station != BlockmateStation.NONE && station != BlockmateStation.FURNACE && overStation(event.x(), event.y())
				&& this.minecraft != null && this.minecraft.gameMode != null) {
			this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, BlockmateMenu.BUTTON_STATION);
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	/** Explicaciones al pasar el ratón: vida, XP, modo, ranuras vacías y uso del silbato. */
	private void showHelp(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		int x = mouseX - this.leftPos;
		int y = mouseY - this.topPos;
		List<Component> lines = null;
		BlockmateStation station = station();
		if (station != BlockmateStation.NONE && overStation(mouseX, mouseY)) {
			lines = station == BlockmateStation.FURNACE
					? List.of(station.title(), Component.translatable("blockmates.station.furnace.tip"))
					: List.of(station.title(), Component.translatable("blockmates.station.click"));
		} else if (x >= MODEL_X1 && x < MODEL_X2 && y >= MODEL_Y1 + 36 && y < MODEL_Y1 + 51) {
			lines = List.of(Component.translatable("blockmates.gui.tip.health", this.menu.getHealth(), this.menu.getMaxHealth()));
		} else if (x >= MODEL_X1 && x < MODEL_X2 && y >= MODEL_Y1 + 51 && y < MODEL_Y2) {
			lines = List.of(Component.translatable("blockmates.gui.tip.xp", this.menu.getXp(), this.menu.getXpToNext()));
		} else if (x >= MODEL_X1 && x < MODEL_X2 && y >= MODEL_Y1 && y < MODEL_Y1 + 36) {
			lines = List.of(Component.translatable("blockmates.gui.tip.whistle.head"),
					Component.translatable("blockmates.gui.tip.whistle.shoulder"),
					Component.translatable("blockmates.gui.tip.whistle.pack"));
		} else if (x >= 100 && x < this.imageWidth - 4 && y >= 4 && y < 16) {
			lines = List.of(Component.translatable("blockmates.gui.tip.mode"));
		} else if (this.hoveredSlot != null && this.hoveredSlot.index < 2 && !this.hoveredSlot.hasItem()) {
			lines = List.of(Component.translatable("blockmates.gui.tip.equipment"));
		}
		if (lines != null) {
			graphics.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		// El nombre puesto con etiqueta puede ser largo: se recorta para no pisar el modo
		graphics.text(this.font, this.font.plainSubstrByWidth(this.title.getString(), 110), 8, 6, 0xFF404040, false);

		// Modo actual, a la derecha del título
		BlockmateEntity.Mode mode = BlockmateEntity.Mode.fromId(this.menu.getModeId());
		Component modeLabel = Component.translatable("blockmates.gui.mode." + mode.name().toLowerCase(java.util.Locale.ROOT) + ".short");
		graphics.text(this.font, modeLabel, this.imageWidth - 8 - this.font.width(modeLabel), 6, 0xFF1565C0, false);

		// Nivel (arriba a la izquierda de la caja del modelo) y vida con texto sobre su barra
		graphics.text(this.font, Component.translatable("blockmates.gui.level_short", this.menu.getLevel()), MODEL_X1 + 3, MODEL_Y1 + 3, 0xFF55FF55, true);
		String hpText = this.menu.getHealth() + "/" + this.menu.getMaxHealth();
		int hpLeft = (MODEL_X1 + MODEL_X2) / 2 - (this.font.width(hpText) + 10) / 2;
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART, hpLeft, MODEL_Y1 + 36, 9, 9);
		graphics.text(this.font, hpText, hpLeft + 10, MODEL_Y1 + 37, 0xFFFFFFFF, true);

		graphics.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xFF404040, false);
		showHelp(graphics, mouseX, mouseY);
	}
}
