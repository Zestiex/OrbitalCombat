package com.zestiex.orbitalcombat.mixin;

import com.zestiex.orbitalcombat.OrbitalCombat;
import com.zestiex.orbitalcombat.combat.ShieldMechanics;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * Intercepts incoming damage on {@link ServerPlayer} to apply disabled-shield damage reduction.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
	@ModifyArgs(
			method = "hurtServer",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/world/entity/player/Player;hurtServer(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)Z"
			)
	)
	private void orbitalCombat$modifyIncomingDamage(Args args) {
		DamageSource damageSource = args.get(1);
		float amount = args.get(2);
		float modified = ShieldMechanics.modifyIncomingDamage(
				(ServerPlayer) (Object) this,
				damageSource,
				amount,
				OrbitalCombat.getConfig()
		);
		args.set(2, modified);
	}
}
