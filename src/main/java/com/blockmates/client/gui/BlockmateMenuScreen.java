package com.blockmates.client.gui;

import com.blockmates.client.BlockmatesClient;
import com.blockmates.entity.blockmate.BlockmateEntity;
import com.blockmates.entity.blockmate.BlockmateStation;
import com.blockmates.inventory.BlockmateActionMenu;
import com.blockmates.item.BlockmateItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Menú del Blockmate: una ficha con su modelo (sigue al ratón), vida en corazones, nivel y experiencia, lo que está
 * haciendo y lo que lleva en las manos; debajo, sus cuatro modos y las acciones. Se abre con clic derecho o con la
 * tecla del menú (B), que también lo cierra.
 */
public class BlockmateMenuScreen extends AbstractContainerScreen<BlockmateActionMenu> {
	private static final int WIDTH = 268;
	private static final int HEIGHT = 186;
	private static final int PAD = 7;

	// Caja del modelo, columna de datos y columna de las manos, en coordenadas de la ficha
	private static final int MODEL_X1 = PAD, MODEL_Y1 = PAD, MODEL_X2 = PAD + 62, MODEL_Y2 = PAD + 78;
	private static final int INFO_X = MODEL_X2 + 8;
	private static final int SLOT_X = WIDTH - PAD - 18;
	private static final int INFO_RIGHT = SLOT_X - 6;
	private static final int MAIN_SLOT_Y = PAD, OFF_SLOT_Y = PAD + 20;
	private static final int STATUS_Y = 30;
	private static final int HEARTS_Y = 41;
	private static final int MODES_Y = MODEL_Y2 + 6;
	private static final int ACTIONS_Y = MODES_Y + 24;

	private static final Identifier HEART_CONTAINER = Identifier.withDefaultNamespace("hud/heart/container");
	private static final Identifier HEART_FULL = Identifier.withDefaultNamespace("hud/heart/full");
	private static final Identifier HEART_HALF = Identifier.withDefaultNamespace("hud/heart/half");
	private static final Identifier XP_BACKGROUND = Identifier.withDefaultNamespace("container/villager/experience_bar_background");
	private static final Identifier XP_CURRENT = Identifier.withDefaultNamespace("container/villager/experience_bar_current");
	private static final Identifier SLOT = Identifier.withDefaultNamespace("container/slot");
	private static final Identifier EMPTY_MAIN = Identifier.withDefaultNamespace("container/slot/sword");
	private static final Identifier EMPTY_OFF = Identifier.withDefaultNamespace("container/slot/shield");

	/** Icono de cada modo, en el orden de BlockmateEntity.Mode. */
	private static final ItemStack[] MODE_ICONS = {
			new ItemStack(Items.OAK_STAIRS), new ItemStack(Items.LEAD), new ItemStack(Items.SHIELD), new ItemStack(Items.LEATHER_BOOTS)};

	private final List<IconButton> modeButtons = new ArrayList<>();
	/** Lo que decide qué botones hay: si se encontró el Blockmate, su estación y dónde lo llevas. */
	private String layout = "";

	public BlockmateMenuScreen(BlockmateActionMenu menu, Inventory playerInventory, Component title) {
		super(menu, playerInventory, title, WIDTH, HEIGHT);
	}

	private BlockmateEntity blockmate() {
		return this.minecraft != null && this.minecraft.level != null
				&& this.minecraft.level.getEntity(this.menu.getBlockmateEntityId()) instanceof BlockmateEntity found ? found : null;
	}

	private String currentLayout() {
		BlockmateEntity blockmate = blockmate();
		return blockmate == null ? "-" : BlockmateStation.of(blockmate.getBlockmateType()) + "/" + this.menu.getCarrySlot();
	}

	@Override
	protected void init() {
		super.init();
		this.modeButtons.clear();
		this.layout = currentLayout();

		BlockmateEntity blockmate = blockmate();
		BlockmateStation station = blockmate == null ? BlockmateStation.NONE : BlockmateStation.of(blockmate.getBlockmateType());
		int left = this.leftPos + PAD;
		int inner = WIDTH - 2 * PAD;

		// Modos: cuatro botones con icono; el que está en uso se ve marcado
		BlockmateEntity.Mode[] modes = BlockmateEntity.Mode.values();
		int modeWidth = (inner - 3 * (modes.length - 1)) / modes.length;
		for (int i = 0; i < modes.length; i++) {
			String name = modes[i].name().toLowerCase(Locale.ROOT);
			int index = i;
			IconButton button = new IconButton(left + i * (modeWidth + 3), this.topPos + MODES_Y, modeWidth,
					Component.translatable("blockmates.gui.mode." + name + ".short"), MODE_ICONS[i],
					pressed -> click(BlockmateActionMenu.MODE_BASE + index));
			button.setTooltip(Tooltip.create(Component.translatable("blockmates.menu.mode." + name + ".tip")));
			this.modeButtons.add(addRenderableWidget(button));
		}

		// Acciones en dos columnas
		List<IconButton> actions = new ArrayList<>();
		if (station != BlockmateStation.NONE) {
			actions.add(action(station.title(), new ItemStack(station.icon()), "blockmates.menu.station.tip", BlockmateActionMenu.STATION));
		}
		actions.add(action(Component.translatable("blockmates.menu.inventory"), new ItemStack(Items.CHEST),
				"blockmates.menu.inventory.tip", BlockmateActionMenu.INVENTORY));
		int carry = this.menu.getCarrySlot();
		IconButton dismount = action(Component.translatable("blockmates.menu.dismount"), new ItemStack(Items.LADDER),
				"blockmates.menu.dismount.tip", BlockmateActionMenu.DISMOUNT);
		IconButton head = action(Component.translatable("blockmates.menu.head"), new ItemStack(Items.LEATHER_HELMET),
				"blockmates.menu.head.tip", BlockmateActionMenu.HEAD);
		IconButton shoulder = action(Component.translatable("blockmates.menu.shoulder"), new ItemStack(Items.FEATHER),
				"blockmates.menu.shoulder.tip", BlockmateActionMenu.SHOULDER);
		if (carry == BlockmateEntity.CARRY_HEAD) {
			actions.add(dismount);
			actions.add(shoulder);
		} else if (carry != BlockmateEntity.CARRY_NONE) {
			actions.add(head);
			actions.add(dismount);
		} else {
			actions.add(head);
			actions.add(shoulder);
		}
		// El icono de empaquetar es el propio Blockmate empaquetado (el objeto que te llevas)
		ItemStack packIcon = blockmate == null ? new ItemStack(Items.BUNDLE)
				: BlockmateItem.createWithData(blockmate.getBlockmateType(), this.menu.getLevel());
		actions.add(action(Component.translatable("blockmates.menu.pack"), packIcon,
				"blockmates.menu.pack.tip", BlockmateActionMenu.PACK));
		IconButton close = new IconButton(0, 0, 0, Component.translatable("blockmates.menu.close"), ItemStack.EMPTY, pressed -> onClose());
		actions.add(close);

		int half = (inner - 4) / 2;
		for (int i = 0; i < actions.size(); i++) {
			IconButton button = actions.get(i);
			boolean alone = i == actions.size() - 1 && i % 2 == 0;
			button.setX(left + (i % 2) * (half + 4));
			button.setY(this.topPos + ACTIONS_Y + (i / 2) * 22);
			button.setWidth(alone ? inner : half);
			addRenderableWidget(button);
		}
		if (blockmate == null) {
			// Aún no llegaron sus datos (o ya no está cerca): solo se puede cerrar
			for (IconButton button : actions) {
				button.active = button == close;
			}
			for (IconButton button : this.modeButtons) {
				button.active = false;
			}
		}
		markMode();
	}

	private IconButton action(Component label, ItemStack icon, String tooltip, int id) {
		IconButton button = new IconButton(0, 0, 0, label, icon, pressed -> click(id));
		button.setTooltip(Tooltip.create(Component.translatable(tooltip)));
		return button;
	}

	private void click(int id) {
		if (this.minecraft != null && this.minecraft.gameMode != null) {
			this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
		}
	}

	private void markMode() {
		int mode = this.menu.getModeId();
		for (int i = 0; i < this.modeButtons.size(); i++) {
			this.modeButtons.get(i).selected = i == mode;
		}
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		// Los datos del Blockmate llegan justo después de abrir el menú y cambian si lo subes o lo bajas
		if (!currentLayout().equals(this.layout)) {
			rebuildWidgets();
		}
		markMode();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (BlockmatesClient.menuKey() != null && BlockmatesClient.menuKey().matches(event)) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	/** Hueco hundido estilo vanilla: borde oscuro arriba/izquierda, claro abajo/derecha. */
	private static void inset(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int fill) {
		graphics.fill(x1, y1, x2, y2, 0xFF373737);
		graphics.fill(x1 + 1, y1 + 1, x2, y2, 0xFFFFFFFF);
		graphics.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, fill);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		int left = this.leftPos;
		int top = this.topPos;
		int right = left + WIDTH;
		int bottom = top + HEIGHT;

		// Ficha estilo contenedor vanilla
		graphics.fill(left, top, right, bottom, 0xFF000000);
		graphics.fill(left + 1, top + 1, right - 2, bottom - 2, 0xFFFFFFFF);
		graphics.fill(left + 3, top + 3, right - 1, bottom - 1, 0xFF555555);
		graphics.fill(left + 3, top + 3, right - 3, bottom - 3, 0xFFC6C6C6);
		// Separador entre la ficha y los botones
		graphics.fill(left + PAD, top + MODES_Y - 4, right - PAD, top + MODES_Y - 3, 0xFF8B8B8B);
		graphics.fill(left + PAD, top + MODES_Y - 3, right - PAD, top + MODES_Y - 2, 0xFFFFFFFF);

		inset(graphics, left + MODEL_X1, top + MODEL_Y1, left + MODEL_X2, top + MODEL_Y2, 0xFF000000);
		BlockmateEntity blockmate = blockmate();
		if (blockmate != null) {
			float scale = Mth.clamp(52.0F / Math.max(0.3F, blockmate.getBbHeight()), 15.0F, 90.0F);
			InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, left + MODEL_X1 + 1, top + MODEL_Y1 + 1,
					left + MODEL_X2 - 1, top + MODEL_Y2 - 1, (int) scale, 0.0625F, mouseX, mouseY, blockmate);
		}

		extractHearts(graphics, left + INFO_X, top + HEARTS_Y);

		// Experiencia: el nivel y la barra del aldeano
		int xpY = top + xpRowY();
		int barX = left + INFO_X + levelWidth() + 4;
		int xp = this.menu.getXp();
		int xpToNext = Math.max(1, this.menu.getXpToNext());
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, XP_BACKGROUND, barX, xpY + 2, 102, 5);
		int progress = Mth.clamp(Math.round(102.0F * xp / xpToNext), 0, 102);
		if (progress > 0) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, XP_CURRENT, 102, 5, 0, 0, barX, xpY + 2, progress, 5);
		}

		// Lo que lleva en las manos: arma o herramienta arriba, escudo abajo (vacías muestran su silueta)
		for (int i = 0; i < 2; i++) {
			int slotY = top + (i == 0 ? MAIN_SLOT_Y : OFF_SLOT_Y);
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT, left + SLOT_X, slotY, 18, 18);
			ItemStack stack = held(blockmate, i == 0);
			if (stack.isEmpty()) {
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, i == 0 ? EMPTY_MAIN : EMPTY_OFF, left + SLOT_X + 1, slotY + 1, 16, 16);
			} else {
				graphics.item(stack, left + SLOT_X + 1, slotY + 1);
				graphics.itemDecorations(this.font, stack, left + SLOT_X + 1, slotY + 1);
			}
		}
	}

	private static ItemStack held(BlockmateEntity blockmate, boolean main) {
		return blockmate == null ? ItemStack.EMPTY : (main ? blockmate.getMainHandItem() : blockmate.getOffhandItem());
	}

	private Component levelLabel() {
		return Component.translatable("blockmates.gui.level_short", this.menu.getLevel());
	}

	private int levelWidth() {
		return this.font.width(levelLabel());
	}

	/** Filas de corazones: los que caben en la vida máxima; cada corazón son 2 puntos de vida, como los del jugador. */
	private int heartRows() {
		int hearts = Math.max(1, Mth.ceil(this.menu.getMaxHealth() / 2.0F));
		return Mth.clamp(Mth.ceil(hearts / 10.0F), 1, 3);
	}

	/** Separación entre filas de corazones (se juntan si hay muchas, como en la barra del jugador). */
	private int heartRowHeight() {
		return Math.max(10 - (heartRows() - 2), 3);
	}

	private int xpRowY() {
		return HEARTS_Y + (heartRows() - 1) * heartRowHeight() + 9 + 3;
	}

	private void extractHearts(GuiGraphicsExtractor graphics, int x, int y) {
		int hp = Math.max(0, this.menu.getHealth());
		int maxHp = Math.max(1, this.menu.getMaxHealth());
		int hearts = Math.min(30, Mth.ceil(maxHp / 2.0F));
		// Con 30 corazones o más, cada uno vale lo proporcional, para que todo quepa en tres filas
		float perHeart = maxHp > 60 ? maxHp / 30.0F : 2.0F;
		int rowHeight = heartRowHeight();
		long time = this.minecraft != null && this.minecraft.level != null ? this.minecraft.level.getGameTime() : 0L;
		boolean shaking = hp <= maxHp * 0.25F;
		for (int i = 0; i < hearts; i++) {
			int heartX = x + (i % 10) * 8;
			int heartY = y + (i / 10) * rowHeight;
			if (shaking) {
				// Con poca vida tiemblan, como los del jugador
				heartY += (int) (((time * 31L + i * 17L) >> 1) % 2L);
			}
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART_CONTAINER, heartX, heartY, 9, 9);
			float filled = hp - i * perHeart;
			if (filled >= perHeart * 0.75F) {
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART_FULL, heartX, heartY, 9, 9);
			} else if (filled >= perHeart * 0.25F) {
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART_HALF, heartX, heartY, 9, 9);
			}
		}
	}

	/** Qué está haciendo, en palabras, y de qué color es su punto. */
	private Component status(BlockmateEntity blockmate, int[] color) {
		if (blockmate == null) {
			color[0] = 0xFF8B8B8B;
			return Component.translatable("blockmates.menu.state.far");
		}
		int carry = this.menu.getCarrySlot();
		if (carry != BlockmateEntity.CARRY_NONE) {
			color[0] = 0xFFFF55FF;
			return Component.translatable(carry == BlockmateEntity.CARRY_HEAD ? "blockmates.menu.state.head" : "blockmates.menu.state.shoulder");
		}
		if (this.menu.isWorking()) {
			color[0] = 0xFFFFD83D;
			ItemStack tool = blockmate.getMainHandItem();
			String task = tool.is(ItemTags.PICKAXES) ? "mine" : tool.is(ItemTags.AXES) ? "chop" : tool.is(ItemTags.HOES) ? "farm" : "dig";
			return Component.translatable("blockmates.menu.state.work." + task);
		}
		BlockmateEntity.Mode mode = BlockmateEntity.Mode.fromId(this.menu.getModeId());
		color[0] = switch (mode) {
			case SIT -> 0xFFFFAA00;
			case GUARD -> 0xFFFF5555;
			case WANDER -> 0xFF55FFFF;
			default -> 0xFF55FF55;
		};
		Component text = Component.translatable("blockmates.menu.state." + mode.name().toLowerCase(Locale.ROOT));
		int distance = this.minecraft == null || this.minecraft.player == null ? 0 : Math.round(blockmate.distanceTo(this.minecraft.player));
		return distance >= 4 ? Component.translatable("blockmates.menu.state.distance", text, distance) : text;
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		BlockmateEntity blockmate = blockmate();
		int width = INFO_RIGHT - INFO_X;

		// Nombre y tipo
		graphics.text(this.font, this.font.plainSubstrByWidth(this.title.getString(), width), INFO_X, 9, 0xFF404040, false);
		if (blockmate != null) {
			Component type = Component.translatable("blockmates.menu.type", blockmate.getBlockmateType().getDisplayName());
			graphics.text(this.font, this.font.plainSubstrByWidth(type.getString(), width), INFO_X, 19, 0xFF707070, false);
		}

		// Qué está haciendo, con su punto de color
		int[] color = {0};
		Component status = status(blockmate, color);
		graphics.fill(INFO_X, STATUS_Y + 2, INFO_X + 4, STATUS_Y + 6, 0xFF000000 | color[0]);
		graphics.fill(INFO_X, STATUS_Y + 2, INFO_X + 4, STATUS_Y + 3, 0x40FFFFFF);
		graphics.text(this.font, this.font.plainSubstrByWidth(status.getString(), width - 7), INFO_X + 7, STATUS_Y, 0xFF404040, false);

		// Vida en números junto a los corazones, y el nivel antes de su barra
		String hp = this.menu.getHealth() + "/" + this.menu.getMaxHealth();
		int firstRow = Mth.clamp(Mth.ceil(this.menu.getMaxHealth() / 2.0F), 1, 10);
		graphics.text(this.font, hp, INFO_X + firstRow * 8 + 4, HEARTS_Y + 1, 0xFF404040, false);
		graphics.text(this.font, levelLabel(), INFO_X, xpRowY(), 0xFF3C8527, false);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		int x = mouseX - this.leftPos;
		int y = mouseY - this.topPos;
		BlockmateEntity blockmate = blockmate();
		if (x >= SLOT_X && x < SLOT_X + 18 && ((y >= MAIN_SLOT_Y && y < MAIN_SLOT_Y + 18) || (y >= OFF_SLOT_Y && y < OFF_SLOT_Y + 18))) {
			ItemStack stack = held(blockmate, y < OFF_SLOT_Y);
			if (stack.isEmpty()) {
				graphics.setTooltipForNextFrame(Component.translatable("blockmates.menu.holding.empty"), mouseX, mouseY);
			} else {
				graphics.setTooltipForNextFrame(this.font, stack, mouseX, mouseY);
			}
		} else if (x >= INFO_X && x < INFO_RIGHT && y >= HEARTS_Y && y < xpRowY() - 1) {
			graphics.setTooltipForNextFrame(Component.translatable("blockmates.gui.tip.health", this.menu.getHealth(), this.menu.getMaxHealth()), mouseX, mouseY);
		} else if (x >= INFO_X && x < INFO_RIGHT && y >= xpRowY() - 1 && y < xpRowY() + 9) {
			graphics.setTooltipForNextFrame(Component.translatable("blockmates.gui.tip.xp", this.menu.getXp(), this.menu.getXpToNext()), mouseX, mouseY);
		}
	}

	/** Botón vanilla con un objeto como icono a la izquierda; el modo en uso se dibuja marcado. */
	private static final class IconButton extends Button {
		private final ItemStack icon;
		boolean selected;

		IconButton(int x, int y, int width, Component label, ItemStack icon, OnPress onPress) {
			super(x, y, width, 20, label, onPress, DEFAULT_NARRATION);
			this.icon = icon;
			setOverrideRenderHighlightedSprite(() -> this.selected || this.isHoveredOrFocused());
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
			extractDefaultSprite(graphics);
			Font font = Minecraft.getInstance().font;
			int textLeft = getX() + 6;
			if (!this.icon.isEmpty()) {
				graphics.fakeItem(this.icon, getX() + 2, getY() + 2);
				textLeft = getX() + 20;
			}
			// El modo en uso: borde resaltado, texto amarillo y una línea verde abajo
			int color = !this.active ? 0xFFA0A0A0 : this.selected ? 0xFFFFFF55 : 0xFFFFFFFF;
			int room = getX() + getWidth() - 3 - textLeft;
			String text = font.plainSubstrByWidth(getMessage().getString(), Math.max(0, room));
			int textX = this.icon.isEmpty() ? getX() + (getWidth() - font.width(text)) / 2 : textLeft;
			graphics.text(font, text, textX, getY() + 6, color, true);
			if (this.selected) {
				graphics.fill(getX() + 2, getY() + getHeight() - 3, getX() + getWidth() - 2, getY() + getHeight() - 2, 0xFF55FF55);
			}
		}
	}
}
