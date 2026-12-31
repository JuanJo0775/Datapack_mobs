package com.datapackmobs.mixin.block;

import com.datapackmobs.defense.DefenseEventManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BellBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Detecta el uso de una campana por parte de un jugador en el servidor y
 * solicita el evento de defensa del asentamiento.
 */
@Mixin(BellBlock.class)
public abstract class BellBlockMixin {

    @Inject(
        method = "attemptToRing(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z",
        at = @At("RETURN")
    )
    private void datapackmobs$onPlayerRing(
        Entity pEntity,
        Level pLevel,
        BlockPos pPos,
        Direction pDirection,
        CallbackInfoReturnable<Boolean> cir
    ) {
        if (cir.getReturnValueZ()
            && pLevel instanceof ServerLevel serverLevel
            && pEntity instanceof ServerPlayer player) {
            DefenseEventManager.tryActivate(serverLevel, player, pPos, "bell");
        }
    }
}
