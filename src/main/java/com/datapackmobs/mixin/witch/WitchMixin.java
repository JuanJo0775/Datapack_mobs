package com.datapackmobs.mixin.witch;

import com.datapackmobs.AlliedIllager;
import com.datapackmobs.goal.AlliedGoals;
import com.datapackmobs.goal.AlliedHealAllyGoal;
import com.datapackmobs.hostility.AlliedHostilityRules;
import com.datapackmobs.mixin.MobAccessor;
import com.datapackmobs.potion.AlliedWitchPotion;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Reemplaza los objetivos vanilla de la Witch (ataque a jugadores y alerta en
 * grupo) por {@link AlliedGoals}: solo monstruos hostiles y provocacion
 * individual. Conserva {@code NearestHealableRaiderTargetGoal} y anade apoyo
 * contextual a aliados heridos.
 *
 * <p>{@code performRangedAttack} se sustituye por completo para aplicar la
 * tabla de decision de {@link AlliedWitchPotion}, mantener la auto-curacion
 * vanilla de {@code aiStep} y evitar splash danino/curador sobre aliados o
 * enemigos equivocados.
 */
@Mixin(Witch.class)
public abstract class WitchMixin implements AlliedIllager {

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void registerAlliedGoals(CallbackInfo ci) {
        Witch witch = (Witch) (Object) this;
        GoalSelector targetSelector = ((MobAccessor) this).getTargetSelector();
        AlliedGoals.install(witch, targetSelector);
        // Prioridad 2 (soporte) por debajo de HurtByTarget (1) y por encima
        // de AlliedTargetGoal (3). El goal vanilla de curacion en raid sigue
        // presente y tambien pasa por performRangedAttack contextual.
        targetSelector.addGoal(2, new AlliedHealAllyGoal(witch));
    }

    @Inject(method = "performRangedAttack", at = @At("HEAD"), cancellable = true)
    private void alliedPerformRangedAttack(
        LivingEntity pTarget,
        float pVelocity,
        CallbackInfo ci
    ) {
        ci.cancel();
        Witch witch = (Witch) (Object) this;
        if (AlliedHostilityRules.isRetreating(witch)) {
            witch.setTarget(null);
            return;
        }
        if (pTarget == null || witch.isDrinkingPotion()) {
            return;
        }
        if (!(witch.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        if (AlliedHostilityRules.isHostileMonster(pTarget)) {
            List<LivingEntity> nearby = AlliedWitchPotion.nearbySplashTargets(witch, pTarget);
            AlliedWitchPotion choice = AlliedWitchPotion.selectForEnemy(witch, pTarget, nearby);
            if (choice != null) {
                throwPotion(witch, serverLevel, pTarget, choice.potion());
            }
            return;
        }

        if (AlliedHostilityRules.isHealableFriendly(pTarget)) {
            // Si ya no cumple el umbral (o es no muerto), cerrar el objetivo
            // para no dejar a la Witch persiguiendo a un aliado sano.
            if (pTarget == witch
                || pTarget.isInvertedHealAndHarm()
                || pTarget.getHealth() >= pTarget.getMaxHealth()
                    * AlliedWitchPotion.HEAL_THRESHOLD_FRACTION) {
                witch.setTarget(null);
                return;
            }
            List<LivingEntity> nearby = AlliedWitchPotion.nearbySplashTargets(witch, pTarget);
            AlliedWitchPotion choice = AlliedWitchPotion.selectForAlly(pTarget, nearby);
            if (choice != null) {
                throwPotion(witch, serverLevel, pTarget, choice.potion());
            }
            // El objetivo de apoyo es temporal: se limpia siempre para evitar
            // bucles de target; el cooldown del goal controla reintentos.
            witch.setTarget(null);
            return;
        }

        if (pTarget instanceof Player) {
            // Provocacion individual (HurtByTargetGoal): respuesta limitada y
            // sin dano directo, solo si no salpica a aliados/protegidos.
            List<LivingEntity> nearby = AlliedWitchPotion.nearbySplashTargets(witch, pTarget);
            AlliedWitchPotion choice = AlliedWitchPotion.selectForRetaliation(pTarget, nearby);
            if (choice != null) {
                throwPotion(witch, serverLevel, pTarget, choice.potion());
            }
            witch.setTarget(null);
            return;
        }

        // Cualquier otro objetivo (protegido/neutral) no debe ser atacado.
        witch.setTarget(null);
    }

    private static void throwPotion(
        Witch pWitch,
        ServerLevel pServer,
        LivingEntity pTarget,
        Holder<Potion> pPotion
    ) {
        Vec3 delta = pTarget.getDeltaMovement();
        double d0 = pTarget.getX() + delta.x - pWitch.getX();
        double d1 = pTarget.getEyeY() - 1.1D - pWitch.getY();
        double d2 = pTarget.getZ() + delta.z - pWitch.getZ();
        double distance = Math.sqrt(d0 * d0 + d2 * d2);

        ItemStack stack = PotionContents.createItemStack(Items.SPLASH_POTION, pPotion);
        Projectile.ProjectileFactory<ThrownSplashPotion> factory =
            (level, shooter, itemStack) -> new ThrownSplashPotion(level, shooter, itemStack);
        Projectile.spawnProjectileUsingShoot(
            factory,
            pServer,
            stack,
            pWitch,
            d0,
            d1 + distance * 0.2D,
            d2,
            distance <= 2.0D ? 0.45F : 0.75F,
            pWitch.rangedAttackUncertainty(pServer));

        if (!pWitch.isSilent()) {
            pWitch.level().playSound(
                null,
                pWitch.getX(),
                pWitch.getY(),
                pWitch.getZ(),
                SoundEvents.WITCH_THROW,
                pWitch.getSoundSource(),
                1.0F,
                0.8F + pWitch.getRandom().nextFloat() * 0.4F);
        }
    }
}
