package com.islandterritory.rpstatus;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "wcesic",
   value = {Dist.CLIENT}
)
public final class ClientRpStatusRenderer {
   private static boolean activitySent;

   private ClientRpStatusRenderer() {
   }

   @SubscribeEvent
   public static void onTick(Post event) {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null && RpStatusTags.isClientAfk(player.getUUID())) {
         if (player.input.forwardImpulse != 0.0F || player.input.leftImpulse != 0.0F || player.input.jumping || player.input.shiftKeyDown) {
            sendActivity();
         }
      } else {
         activitySent = false;
      }
   }

   public static void sendActivity() {
      LocalPlayer player = Minecraft.getInstance().player;
      if (player != null && RpStatusTags.isClientAfk(player.getUUID()) && !activitySent) {
         activitySent = true;
         PacketDistributor.sendToServer(RpStatusTags.ActivityPayload.INSTANCE, new CustomPacketPayload[0]);
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut event) {
      activitySent = false;
      RpStatusTags.clearClientStates();
   }
}
