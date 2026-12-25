package com.blockmates.client.gui;

import com.blockmates.client.BlockmatesClient;
import com.blockmates.entity.blockmate.BlockmateEntity;
import com.blockmates.entity.blockmate.BlockmateStation;
import com.blockmates.inventory.BlockmateMenu;
import com.blockmates.item.BlockmateItem;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * La pantalla del Blockmate, todo en una ventana:
 * <ul>
 *   <li>arriba, su nombre y lo que está haciendo; su vida en corazones, su nivel y su barra de experiencia;</li>
 *   <li>en medio, su equipo (arma o herramienta, y escudo), su modelo (sigue al ratón) y su inventario 3x3;</li>
 *   <li>abajo, tu inventario;</li>
 *   <li>a la izquierda, una columna de botones: sus cuatro modos y, debajo, su estación, subirlo a tu cabeza u hombro
 *   (o bajarlo) y empaquetarlo. Cada botón explica lo que hace al pasar el ratón.</li>
 * </ul>
 * Se cierra con Esc, con la tecla del inventario o con la del menú del Blockmate (B).
 */
public class BlockmateScreen extends AbstractContainerScreen<BlockmateMenu> {
	private static final int WIDTH = 176;
	private static final int HEIGHT = BlockmateMenu.PLAYER_INVENTORY_Y + 82;

	// Cabecera
	private static final int HEARTS_Y = 18;
	private static final int XP_Y = 30;
	private static final int XP_WIDTH = 160;
	// Caja del modelo, entre el equipo y su inventario
	private static final int MODEL_X1 = 26, MODEL_Y1 = BlockmateMenu.STORAGE_Y - 1;
	private static final int MODEL_X2 = BlockmateMenu.STORAGE_X - 5, MODEL_Y2 = BlockmateMenu.STORAGE_Y + 53;
	// Columna de botones, pegada al lado izquierdo de la ventana
	private static final int WING_LEFT = -25;
	private static final int BUTTON_X = -22;
	private static final int MODES_TOP = 5;
	private static final int ACTIONS_TOP = MODES_TOP + 4 * 22 + 6;
	/** La columna hace que el conjunto sea más ancho: se desplaza para que quede centrado. */
	private static final int CENTER_SHIFT = -WING_LEFT / 2;

	private static final Identifier SLOT = Identifier.withDefaultNamespace("container/slot");
	private static final Identifier HEART_CONTAINER = Identifier.withDefaultNamespace("hud/heart/container");
	private static final Identifier HEART_FULL = Identifier.withDefaultNamespace("hud/heart/full");
	private static final Identifier HEART_HALF = Identifier.withDefaultNamespace("hud/heart/half");
	private static final Identifier XP_BACKGROUND = Identifier.withDefaultNamespace("hud/experience_bar_background");
	private static final Identifier XP_PROGRESS = Identifier.withDefaultNamespace("hud/experience_bar_progress");

	private final List<IconButton> modeButtons = new ArrayList<>();
	private final List<IconButton> allButtons = new ArrayList<>();
	private int actionCount;
	/** El clic empezó en un botón: al soltarlo no se trata como un clic en la ventana (no tira lo que llevas). */
	private boolean releaseAfterButton;
	/** Lo que decide qué botones hay: si ya llegaron sus datos, su estación y dónde lo llevas. */
	private String layout = "";

	public BlockmateScreen(BlockmateMenu menu, Inventory playerInventory, Component title) {
		super(menu, playerInventory, title, WIDTH, HEIGHT);
		this.inventoryLabelY = this.imageHeight - 94;
	}

	private BlockmateEntity blockmate() {
		return this.minecraft != null && this.minecraft.level != null
				&& this.minecraft.level.getEntity(this.menu.getBlockmateEntityId()) instanceof BlockmateEntity found ? found : null;
	}

	private String currentLayout() {
		BlockmateEntity blockmate = blockmate();
		return blockmate == null ? "-" : blockmate.getBlockmateType() + "/" + this.menu.getCarrySlot() + "/" + this.menu.getLevel()
				+ "/" + blockmate.isFrozenStatue();
	}

	/** Aún no llegaron sus datos (justo al abrir la pantalla). */
	private boolean hasData() {
		return this.menu.getMaxHealth() > 0;
	}

	@Override
	protected void init() {
		super.init();
		this.leftPos += CENTER_SHIFT;
		this.modeButtons.clear();
		this.allButtons.clear();
		this.layout = currentLayout();
		BlockmateEntity blockmate = blockmate();
		int x = this.leftPos + BUTTON_X;

		// Sus cuatro modos
		ItemStack[] modeIcons = {new ItemStack(Items.OAK_STAIRS), new ItemStack(Items.LEAD), new ItemStack(Items.SHIELD), new ItemStack(Items.LEATHER_BOOTS)};
		BlockmateEntity.Mode[] modes = BlockmateEntity.Mode.values();
		for (int i = 0; i < modes.length; i++) {
			String name = modes[i].name().toLowerCase(Locale.ROOT);
			int id = BlockmateMenu.MODE_BASE + i;
			IconButton button = new IconButton(x, this.topPos + MODES_TOP + i * 22, modeIcons[i],
					Component.translatable("blockmates.gui.mode." + name + ".short"),
					Component.translatable("blockmates.menu.mode." + name + ".tip"), pressed -> click(id));
			button.active = blockmate != null;
			this.modeButtons.add(addRenderableWidget(button));
			this.allButtons.add(button);
		}

		// Acciones: su estación, cargarlo (o bajarlo) y empaquetarlo
		List<IconButton> actions = new ArrayList<>();
		if (blockmate != null) {
			BlockmateStation station = BlockmateStation.of(blockmate.getBlockmateType());
			if (station != BlockmateStation.NONE) {
				actions.add(action(new ItemStack(station.icon()), station.title(), "blockmates.menu.station.tip", BlockmateMenu.STATION));
			}
			int carry = this.menu.getCarrySlot();
			// Grande (nivel 5 o más) o convertido en estatua de cobre: no se puede cargar, y el botón dice por qué
			String cannotCarry = this.menu.getLevel() > 4 ? "blockmates.msg.too_big" : blockmate.isFrozenStatue() ? "blockmates.msg.statue_heavy" : null;
			IconButton dismount = action(new ItemStack(Items.LADDER), Component.translatable("blockmates.menu.dismount"),
					"blockmates.menu.dismount.tip", BlockmateMenu.DISMOUNT);
			IconButton head = action(new ItemStack(Items.LEATHER_HELMET), Component.translatable("blockmates.menu.head"),
					cannotCarry != null ? cannotCarry : "blockmates.menu.head.tip", BlockmateMenu.HEAD);
			IconButton shoulder = action(new ItemStack(Items.FEATHER), Component.translatable("blockmates.menu.shoulder"),
					cannotCarry != null ? cannotCarry : "blockmates.menu.shoulder.tip", BlockmateMenu.SHOULDER);
			head.active = cannotCarry == null;
			shoulder.active = cannotCarry == null;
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
			actions.add(action(BlockmateItem.createWithData(blockmate.getBlockmateType(), this.menu.getLevel()),
					Component.translatable("blockmates.menu.pack"), "blockmates.menu.pack.tip", BlockmateMenu.PACK));
		}
		this.actionCount = actions.size();
		for (int i = 0; i < actions.size(); i++) {
			IconButton button = actions.get(i);
			button.setPosition(x, this.topPos + ACTIONS_TOP + i * 22);
			addRenderableWidget(button);
			this.allButtons.add(button);
		}
		markMode();
	}

	private IconButton action(ItemStack icon, Component name, String tip, int id) {
		return new IconButton(0, 0, icon, name, Component.translatable(tip), pressed -> click(id));
	}

	private void click(int id) {
		if (this.minecraft != null && this.minecraft.gameMode != null) {
			this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
		}
	}

	private void markMode() {
		int mode = hasData() && blockmate() != null ? this.menu.getModeId() : -1;
		for (int i = 0; i < this.modeButtons.size(); i++) {
			this.modeButtons.get(i).setSelected(i == mode);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		this.releaseAfterButton = false;
		for (IconButton button : this.allButtons) {
			if (button.visible && button.isMouseOver(event.x(), event.y())) {
				this.releaseAfterButton = true;
				break;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (this.releaseAfterButton) {
			// Soltar después de pulsar un botón no deja ni tira el objeto que llevas en el cursor, aunque te salgas
			this.releaseAfterButton = false;
			this.setDragging(false);
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		// Sus datos llegan justo después de abrir la pantalla y cambian si lo subes o lo bajas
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

	private int wingBottom() {
		return ACTIONS_TOP + Math.max(1, this.actionCount) * 22 + 3;
	}

	/** Un clic en la columna de botones no cuenta como "fuera de la ventana" (no tira el objeto que llevas). */
	@Override
	protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top) {
		boolean inWing = mouseX >= left + WING_LEFT && mouseX < left && mouseY >= top && mouseY < top + wingBottom();
		return !inWing && super.hasClickedOutside(mouseX, mouseY, left, top);
	}

	/** Ventana estilo contenedor vanilla. */
	private static void panel(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2) {
		graphics.fill(x1, y1, x2, y2, 0xFF000000);
		graphics.fill(x1 + 1, y1 + 1, x2 - 2, y2 - 2, 0xFFFFFFFF);
		graphics.fill(x1 + 3, y1 + 3, x2 - 1, y2 - 1, 0xFF555555);
		graphics.fill(x1 + 3, y1 + 3, x2 - 3, y2 - 3, 0xFFC6C6C6);
	}

	/** Hueco hundido: borde oscuro arriba/izquierda, claro abajo/derecha. */
	private static void inset(GuiGraphicsExtractor graphics, int x1, int y1, int x2, int y2, int fill) {
		graphics.fill(x1, y1, x2, y2, 0xFF373737);
		graphics.fill(x1 + 1, y1 + 1, x2, y2, 0xFFFFFFFF);
		graphics.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, fill);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		// Oscurece el mundo detrás, como las pantallas de contenedor del juego
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		int left = this.leftPos;
		int top = this.topPos;

		// La columna de botones va detrás de la ventana, así parece una pestaña pegada a ella
		panel(graphics, left + WING_LEFT, top, left + 3, top + wingBottom());
		panel(graphics, left, top, left + WIDTH, top + HEIGHT);

		// Marco de cada ranura (las de equipo vacías muestran la silueta de espada y escudo)
		for (Slot slot : this.menu.slots) {
			if (slot.isActive()) {
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT, left + slot.x - 1, top + slot.y - 1, 18, 18);
			}
		}

		// Su modelo, que sigue al ratón
		inset(graphics, left + MODEL_X1, top + MODEL_Y1, left + MODEL_X2, top + MODEL_Y2, 0xFF000000);
		BlockmateEntity blockmate = blockmate();
		if (blockmate != null) {
			float scale = Mth.clamp(38.0F / Math.max(0.3F, blockmate.getBbHeight()), 15.0F, 80.0F);
			InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, left + MODEL_X1 + 1, top + MODEL_Y1 + 1,
					left + MODEL_X2 - 1, top + MODEL_Y2 - 1, (int) scale, 0.0625F, mouseX, mouseY, blockmate);
		}

		extractHearts(graphics, left + 8, top + HEARTS_Y);
		extractXpBar(graphics, left + 8, top + XP_Y);
	}

	/** Cuántos corazones se dibujan: cada uno son 2 de vida (como los tuyos); con más de 20 de vida, la décima parte. */
	private int heartCount() {
		int maxHp = Math.max(1, this.menu.getMaxHealth());
		return maxHp <= 20 ? Mth.ceil(maxHp / 2.0F) : 10;
	}

	/**
	 * Medios corazones llenos. Con 20 de vida o menos es la vida tal cual (como los tuyos); con más, se reparte en
	 * 10 corazones, sin llegar a vaciarlos si le queda algo ni a llenarlos si está herido.
	 */
	private int filledHalves() {
		int hp = Math.max(0, this.menu.getHealth());
		int maxHp = Math.max(1, this.menu.getMaxHealth());
		if (maxHp <= 20) {
			return hp;
		}
		if (hp <= 0) {
			return 0;
		}
		int halves = Math.round(20.0F * hp / maxHp);
		return Mth.clamp(halves, 1, hp < maxHp ? 19 : 20);
	}

	private void extractHearts(GuiGraphicsExtractor graphics, int x, int y) {
		if (!hasData()) {
			return;
		}
		int hp = this.menu.getHealth();
		int halves = filledHalves();
		long time = this.minecraft != null && this.minecraft.level != null ? this.minecraft.level.getGameTime() : 0L;
		boolean shaking = hp > 0 && hp <= this.menu.getMaxHealth() * 0.25F;
		for (int i = 0; i < heartCount(); i++) {
			int heartX = x + i * 8;
			// Con poca vida tiemblan, como los del jugador
			int heartY = y + (shaking ? (int) (((time * 31L + i * 17L) >> 1) % 2L) : 0);
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART_CONTAINER, heartX, heartY, 9, 9);
			if (halves >= 2 * i + 2) {
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART_FULL, heartX, heartY, 9, 9);
			} else if (halves == 2 * i + 1) {
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART_HALF, heartX, heartY, 9, 9);
			}
		}
	}

	/** La barra de experiencia del jugador, recortada al ancho de la ventana (se conserva su remate derecho). */
	private void extractXpBar(GuiGraphicsExtractor graphics, int x, int y) {
		int progress = Mth.clamp(Math.round((float) XP_WIDTH * this.menu.getXp() / Math.max(1, this.menu.getXpToNext())), 0, XP_WIDTH);
		xpBarPiece(graphics, XP_BACKGROUND, x, y, XP_WIDTH);
		xpBarPiece(graphics, XP_PROGRESS, x, y, progress);
	}

	private static void xpBarPiece(GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, int width) {
		int body = Math.min(width, XP_WIDTH - 3);
		if (body > 0) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, 182, 5, 0, 0, x, y, body, 5);
		}
		if (width > XP_WIDTH - 3) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, 182, 5, 179, 0, x + XP_WIDTH - 3, y, width - (XP_WIDTH - 3), 5);
		}
	}

	/** Qué está haciendo, en pocas palabras, y el color de su punto. */
	private Component status(BlockmateEntity blockmate, int[] color) {
		int carry = this.menu.getCarrySlot();
		if (carry != BlockmateEntity.CARRY_NONE) {
			color[0] = 0xFFFF55FF;
			return Component.translatable(carry == BlockmateEntity.CARRY_HEAD ? "blockmates.menu.state.head" : "blockmates.menu.state.shoulder");
		}
		if (this.menu.isWorking() && blockmate != null) {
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
		return Component.translatable("blockmates.menu.state." + mode.name().toLowerCase(Locale.ROOT));
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		BlockmateEntity blockmate = blockmate();

		// Lo que está haciendo (a la derecha) y su nombre (a la izquierda, recortado si no cabe)
		int[] color = {0};
		Component status = status(blockmate, color);
		int statusWidth = this.font.width(status);
		int statusX = WIDTH - 8 - statusWidth;
		graphics.fill(statusX - 7, 8, statusX - 3, 12, color[0]);
		graphics.fill(statusX - 7, 8, statusX - 3, 9, 0x40FFFFFF);
		graphics.text(this.font, status, statusX, 6, 0xFF404040, false);
		graphics.text(this.font, this.font.plainSubstrByWidth(this.title.getString(), statusX - 7 - 4 - 8), 8, 6, 0xFF404040, false);

		// Vida en números junto a los corazones, y su nivel a la derecha (la vida se recorta si no cabe)
		if (hasData()) {
			Component level = Component.translatable("blockmates.gui.level_short", this.menu.getLevel());
			int levelX = WIDTH - 8 - this.font.width(level);
			graphics.text(this.font, level, levelX, HEARTS_Y + 1, 0xFF3C8527, false);
			int hpX = 8 + heartCount() * 8 + 4;
			String hp = this.font.plainSubstrByWidth(this.menu.getHealth() + "/" + this.menu.getMaxHealth(), Math.max(0, levelX - 4 - hpX));
			graphics.text(this.font, hp, hpX, HEARTS_Y + 1, 0xFF404040, false);
		}

		graphics.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xFF404040, false);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		int x = mouseX - this.leftPos;
		int y = mouseY - this.topPos;
		BlockmateEntity blockmate = blockmate();
		List<Component> lines = null;
		if (!this.menu.getCarried().isEmpty() || !hasData()) {
			// Con un objeto en el cursor no se tapa lo que arrastras
		} else if (y >= 4 && y < 16 && x >= 8 && x < WIDTH - 8) {
			// El nombre completo y su tipo
			lines = new ArrayList<>(List.of(this.title));
			if (blockmate != null) {
				lines.add(Component.translatable("blockmates.menu.type", blockmate.getBlockmateType().getDisplayName()));
			}
		} else if (y >= HEARTS_Y && y < HEARTS_Y + 10 && x >= 8 && x < WIDTH - 8) {
			lines = List.of(Component.translatable("blockmates.gui.tip.health", this.menu.getHealth(), this.menu.getMaxHealth()));
		} else if (y >= XP_Y - 2 && y < XP_Y + 7 && x >= 8 && x < 8 + XP_WIDTH) {
			lines = List.of(Component.translatable("blockmates.gui.tip.xp", this.menu.getXp(), this.menu.getXpToNext()));
		} else if (this.hoveredSlot != null && this.hoveredSlot.index < 2 && !this.hoveredSlot.hasItem()) {
			lines = List.of(Component.translatable("blockmates.gui.tip.equipment"));
		}
		if (lines != null) {
			graphics.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
		}
	}
}
