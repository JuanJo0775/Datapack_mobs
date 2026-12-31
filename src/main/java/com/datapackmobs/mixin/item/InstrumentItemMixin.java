package com.datapackmobs.mixin.item;

import com.datapackmobs.defense.DefenseEventManager;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.InstrumentItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Detecta el uso de cualquier cuerno de cabra (InstrumentItem con componente
 * de instrumento) en el servidor y solicita el evento de defensa.
 */
@Mixin(InstrumentItem.class)
public abstract class InstrumentItemMixin {

    @Inject(method = "use", at = @At("HEAD"))
    private void datapackmobs$onGoatHornUse(
        Level pLevel,
        Player pPlayer,
        InteractionHand pHand,
        CallbackInfoReturnable<InteractionResult> cir
    ) {
        if (!(pLevel instanceof ServerLevel serverLevel)
            || !(pPlayer instanceof ServerPlayer serverPlayer)) {
            return;
        }
        ItemStack stack = pPlayer.getItemInHand(pHand);
        if (stack.get(DataComponents.INSTRUMENT) == null) {
            return;
        }
        DefenseEventManager.tryActivate(
            serverLevel, serverPlayer, serverPlayer.blockPosition(), "goat_horn");
    }
}
