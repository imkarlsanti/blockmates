package com.blockmates.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

/**
 * Botón cuadrado de 20x20 con un objeto como icono (como los de la baliza o las pestañas laterales de otros mods).
 * El nombre y la explicación salen al pasar el ratón. Si está "seleccionado" se dibuja resaltado y con borde verde.
 */
public final class IconButton extends Button {
	public static final int SIZE = 20;
	private static final int SELECTED_COLOR = 0xFF55FF55;

	private final ItemStack icon;
	private boolean selected;

	public IconButton(int x, int y, ItemStack icon, Component name, Component description, OnPress onPress) {
		super(x, y, SIZE, SIZE, name, onPress, DEFAULT_NARRATION);
		this.icon = icon;
		MutableComponent tooltip = name.copy();
		if (description != null) {
			tooltip.append("\n").append(description.copy().withStyle(net.minecraft.ChatFormatting.GRAY));
		}
		setTooltip(Tooltip.create(tooltip));
		setOverrideRenderHighlightedSprite(() -> (this.selected && this.active) || this.isHoveredOrFocused());
	}

	public void setSelected(boolean selected) {
		this.selected = selected;
	}

	public boolean isSelected() {
		return this.selected;
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		extractDefaultSprite(graphics);
		if (!this.icon.isEmpty()) {
			graphics.fakeItem(this.icon, getX() + 2, getY() + 2);
		}
		if (!this.active) {
			// Apagado: el icono también se ve gris
			graphics.fill(getX() + 2, getY() + 2, getX() + 18, getY() + 18, 0x80555555);
		}
		if (this.selected && this.active) {
			graphics.outline(getX() - 1, getY() - 1, getWidth() + 2, getHeight() + 2, SELECTED_COLOR);
		}
	}
}
