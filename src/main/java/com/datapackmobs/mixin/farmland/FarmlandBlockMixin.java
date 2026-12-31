package com.datapackmobs.mixin.farmland;

import com.datapackmobs.AlliedUnit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Evita que las unidades aliadas (incluido el Ravager) conviertan farmland en
 * tierra al caer sobre ella, protegiendo cultivos y construcciones en el
 * alcance inicial. Los mobs no aliados mantienen el comportamiento vanilla.
 */
@Mixin(FarmlandBlock.class)
public abstract class FarmlandBlockMixin {

    @Redirect(
        method = "fallOn",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/FarmlandBlock;turnToBaseBlock(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"
        )
    )
    private void datapackmobs$preventAlliedFarmlandTrample(
        FarmlandBlock pBlock,
        Entity pEntity,
        BlockState pState,
        Level pLevel,
        BlockPos pPos
    ) {
        if (!(pEntity instanceof AlliedUnit)) {
            pBlock.turnToBaseBlock(pEntity, pState, pLevel, pPos);
        }
    }
}
