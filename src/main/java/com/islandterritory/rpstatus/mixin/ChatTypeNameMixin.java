package com.islandterritory.rpstatus.mixin;

import com.islandterritory.rpstatus.RpStatusTags;
import java.util.UUID;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ChatType.Bound;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {ChatType.class},
   priority = 1200
)
public abstract class ChatTypeNameMixin {
   private static final ThreadLocal<UUID> SENDER = new ThreadLocal<>();

   @Inject(
      method = {"bind(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/network/chat/ChatType$Bound;"},
      at = {@At("HEAD")}
   )
   private static void wcesic$rememberSender(ResourceKey<ChatType> key, Entity entity, CallbackInfoReturnable<Bound> callback) {
      if (entity instanceof ServerPlayer player) {
         SENDER.set(player.getUUID());
      } else {
         SENDER.remove();
      }
   }

   @ModifyArg(
      method = {"bind(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/network/chat/Component;)Lnet/minecraft/network/chat/ChatType$Bound;"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/network/chat/ChatType$Bound;<init>(Lnet/minecraft/core/Holder;Lnet/minecraft/network/chat/Component;)V"
      ),
      index = 1
   )
   private static Component wcesic$prefixName(Component name) {
      UUID sender = SENDER.get();
      SENDER.remove();
      return sender == null ? name : RpStatusTags.prefixServerName(sender, name);
   }
}
