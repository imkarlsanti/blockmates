package com.blockmates.client.renderer.entity.state;

import com.blockmates.client.anim.BlockmatePose;
import com.blockmates.entity.blockmate.BlockmateType;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemStack;

public class BlockmateRenderState extends ArmedEntityRenderState {
	public BlockmateType type = BlockmateType.GRASS;
	public int oxidationLevel = 0;
	public boolean hasChest = false;
	public boolean isLit = false;
	public boolean isFrozenStatue = false;
	public boolean isSitting = false;
	public int level = 1;
	public int hp = 10;
	/** Tono de la textura: 1 seco; más oscuro mojado (como el lobo). */
	public float wetShade = 1.0F;
	public int maxHp = 10;
	public ItemStack flowerHead = ItemStack.EMPTY;
	public final ItemStackRenderState flowerState = new ItemStackRenderState();
	public final ItemStackRenderState chestState = new ItemStackRenderState();
	public final ItemStackRenderState fireState = new ItemStackRenderState();
	/** Lo que está comiendo, en sus manos delante de la boca. */
	public final ItemStackRenderState foodState = new ItemStackRenderState();
	/** Cargado por su dueño (en la cabeza o en un hombro): lo dibuja la capa del jugador, sin nada en las manos. */
	public boolean clinging = false;
	/** Dónde va cargado y cómo vuela quien lo lleva (constantes CARRY_ y FLIGHT_ de BlockmateEntity). */
	public int carrySlot = 0;
	public int carryFlight = 0;
	/** Objeto de la mano principal y de la secundaria (determina la animación de cada arma, herramienta o escudo). */
	public WeaponKind mainKind = WeaponKind.NONE;
	public WeaponKind offKind = WeaponKind.NONE;
	/** Marcado como agresivo por la IA (peleando); sirve para la guardia del escudo y el arco tensado. */
	public boolean aggressive = false;
	/** Ticks restantes del empujón del escudo al bloquear un golpe. */
	public int blockTicks = 0;
	/** La animación procedural de este cuadro (la calcula BlockmateAnimator, una por Blockmate). */
	public final BlockmatePose anim = new BlockmatePose();
}
