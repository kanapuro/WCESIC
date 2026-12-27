package com.islandterritory.rpstatus.mixin;

import com.islandterritory.rpstatus.RpStatusTags;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.snowteb.warriorcats_events.effect.ThirstyEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {ThirstyEffect.class},
   remap = false
)
public abstract class WceThirstEffectMixin {
   @Inject(
      method = {"applyEffectTick"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void pauseThirst(LivingEntity entity, int amplifier, CallbackInfoReturnable<Boolean> ci) {
      if (entity instanceof ServerPlayer player && RpStatusTags.isServerAfk(player.getUUID())) {
         ci.setReturnValue(true);
      }
   }
}
