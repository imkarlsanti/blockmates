package com.blockmates.client.renderer.entity.state;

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
	public boolean isFallFlying = false;
	public float flightSpeed = 0.0F;
	public int level = 1;
	public int hp = 10;
	public int maxHp = 10;
	public ItemStack flowerHead = ItemStack.EMPTY;
	public final ItemStackRenderState flowerState = new ItemStackRenderState();
	public final ItemStackRenderState chestState = new ItemStackRenderState();
	public final ItemStackRenderState fireState = new ItemStackRenderState();
	/** Agarrado a la cabeza de su dueno (accesorio puesto). */
	public boolean clinging = false;
	/** Datos de quien lo carga: sitio, tipo de vuelo, paso y movimiento. */
	public int carrySlot = 0;
	public int carryFlight = 0;
	public float ownerWalkPos = 0.0F;
	public float ownerWalkAmount = 0.0F;
	public float ownerVertical = 0.0F;
	public boolean ownerAirborne = false;
	/** Semilla estable por entidad para desfasar acciones y parpadeos. */
	public int seed = 0;
	/** Ticks restantes de la reaccion de alegria (saltitos) y de celebracion (giro al subir de nivel). */
	public int happyTicks = 0;
	public int celebrateTicks = 0;
	public boolean airborne = false;
	public boolean lowHealth = false;
	public boolean sleepy = false;
	/** Objeto de la mano principal y de la secundaria (determina la animación de cada arma, herramienta o escudo). */
	public WeaponKind mainKind = WeaponKind.NONE;
	public WeaponKind offKind = WeaponKind.NONE;
	/** Marcado como agresivo por la IA (peleando); sirve para la guardia del escudo y el arco tensado. */
	public boolean aggressive = false;
	/** Ticks restantes del empujón del escudo al bloquear un golpe. */
	public int blockTicks = 0;
	/** Valores de la animación procedural ya interpolados para este fotograma. */
	public float motionSquash = 0.0F;
	public float motionPitch = 0.0F;
	public float motionRoll = 0.0F;
	public float motionArms = 0.0F;
}
