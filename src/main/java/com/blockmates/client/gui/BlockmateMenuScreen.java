package com.blockmates.client.gui;

import com.blockmates.entity.blockmate.BlockmateEntity;
import com.blockmates.entity.blockmate.BlockmateStation;
import com.blockmates.inventory.BlockmateActionMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Menú del Blockmate: nombre, estado y un botón por acción, centrados sobre el mundo (mismo estilo que Nova Companion). */
public class BlockmateMenuScreen extends AbstractContainerScreen<BlockmateActionMenu> {
	private static final int WIDTH = 204;
	private final List<Button> modeButtons = new ArrayList<>();
	private int top;

	public BlockmateMenuScreen(BlockmateActionMenu menu, Inventory playerInventory, Component title) {
		super(menu, playerInventory, title);
	}

	@Override
	protected void init() {
		super.init();
		this.modeButtons.clear();

		BlockmateEntity blockmate = this.minecraft.level != null
				&& this.minecraft.level.getEntity(this.menu.getBlockmateEntityId()) instanceof BlockmateEntity found ? found : null;
		BlockmateStation station = blockmate == null ? BlockmateStation.NONE : BlockmateStation.of(blockmate.getBlockmateType());

		int left = this.width / 2 - WIDTH / 2;
		int rows = station == BlockmateStation.NONE ? 5 : 6;
		this.top = Math.max(30, this.height / 2 - (rows * 24 + 24) / 2);
		int y = this.top;
		int half = (WIDTH - 4) / 2;

		if (station != BlockmateStation.NONE) {
			action(station.title(), "blockmates.menu.station.tip", BlockmateActionMenu.STATION, left, y, WIDTH);
			y += 24;
		}
		action(Component.translatable("blockmates.menu.inventory"), "blockmates.menu.inventory.tip", BlockmateActionMenu.INVENTORY, left, y, WIDTH);
		y += 24;
		action(Component.translatable("blockmates.menu.head"), "blockmates.menu.head.tip", BlockmateActionMenu.HEAD, left, y, half);
		action(Component.translatable("blockmates.menu.shoulder"), "blockmates.menu.shoulder.tip", BlockmateActionMenu.SHOULDER, left + half + 4, y, half);
		y += 24;

		BlockmateEntity.Mode[] modes = BlockmateEntity.Mode.values();
		int quarter = (WIDTH - 4 * (modes.length - 1)) / modes.length;
		for (int i = 0; i < modes.length; i++) {
			String key = "blockmates.gui.mode." + modes[i].name().toLowerCase(Locale.ROOT) + ".short";
			this.modeButtons.add(action(Component.translatable(key), null, BlockmateActionMenu.MODE_BASE + modes[i].ordinal(),
					left + i * (quarter + 4), y, quarter));
		}
		y += 24;

		action(Component.translatable("blockmates.menu.pack"), "blockmates.menu.pack.tip", BlockmateActionMenu.PACK, left, y, WIDTH);
		y += 24;
		addRenderableWidget(Button.builder(Component.translatable("blockmates.menu.close"), pressed -> onClose())
				.bounds(left, y, WIDTH, 20).build());
		highlightMode();
	}

	private Button action(Component label, String tooltip, int id, int x, int y, int width) {
		Button.Builder builder = Button.builder(label, pressed -> {
			if (this.minecraft.gameMode != null) {
				this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
			}
		}).bounds(x, y, width, 20);
		if (tooltip != null) {
			builder.tooltip(Tooltip.create(Component.translatable(tooltip)));
		}
		return addRenderableWidget(builder.build());
	}

	/** El modo en uso queda apagado, así se ve cuál es. */
	private void highlightMode() {
		for (int i = 0; i < this.modeButtons.size(); i++) {
			this.modeButtons.get(i).active = i != this.menu.getModeId();
		}
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		highlightMode();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		BlockmateEntity.Mode mode = BlockmateEntity.Mode.fromId(this.menu.getModeId());
		graphics.centeredText(this.font, this.title, this.width / 2, this.top - 24, 0xFF52E6FF);
		graphics.centeredText(this.font, Component.translatable("blockmates.menu.status", this.menu.getLevel(),
				this.menu.getHealth(), this.menu.getMaxHealth(), mode.getDisplayName()), this.width / 2, this.top - 12, 0xFFA8A8A8);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		// Sin las etiquetas de contenedor: el título y el estado se dibujan centrados arriba
	}
}
