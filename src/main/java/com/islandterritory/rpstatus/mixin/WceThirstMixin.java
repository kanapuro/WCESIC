package com.islandterritory.rpstatus.mixin;

import com.islandterritory.rpstatus.RpStatusTags;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;
import net.snowteb.warriorcats_events.attachments.PlayerThirst;
import net.snowteb.warriorcats_events.event.ModEventsForge1;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {ModEventsForge1.class},
   remap = false
)
public abstract class WceThirstMixin {
   @Inject(
      method = {"lambda$onPlayerTick$3"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void pauseThirst(ServerPlayer player, Post event, PlayerThirst thirst, CallbackInfo ci) {
      if (RpStatusTags.isServerAfk(player.getUUID())) {
         ci.cancel();
      }
   }
}
