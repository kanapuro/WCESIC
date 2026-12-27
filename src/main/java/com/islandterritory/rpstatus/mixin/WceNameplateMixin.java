package com.islandterritory.rpstatus.mixin;

import com.islandterritory.rpstatus.RpStatusTags;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.snowteb.warriorcats_events.entity.client.WCRenderer;
import net.snowteb.warriorcats_events.entity.custom.wcat.WCatEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {WCRenderer.class},
   remap = false
)
public abstract class WceNameplateMixin {
   private static final UUID EMPTY_UUID = new UUID(0L, 0L);
   private static final ThreadLocal<UUID> CURRENT_PLAYER = ThreadLocal.withInitial(() -> EMPTY_UUID);

   @Inject(
      method = {"render(Lnet/snowteb/warriorcats_events/entity/custom/wcat/WCatEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      at = {@At("HEAD")}
   )
   private void wcesic$rememberPlayer(WCatEntity cat, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo callback) {
      CURRENT_PLAYER.set(cat.getPlayerBoundUuid());
   }

   @Inject(
      method = {"render(Lnet/snowteb/warriorcats_events/entity/custom/wcat/WCatEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      at = {@At("RETURN")}
   )
   private void wcesic$clearPlayer(WCatEntity cat, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo callback) {
      CURRENT_PLAYER.remove();
   }

   @ModifyArg(
      method = {"render(Lnet/snowteb/warriorcats_events/entity/custom/wcat/WCatEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/util/FastColor$ABGR32;color(IIII)I",
         ordinal = 0
      ),
      index = 0
   )
   private int wcesic$hideIconWithMarker(int alpha) {
      UUID player = CURRENT_PLAYER.get();
      return RpStatusTags.getClientStatus(player) == RpStatusTags.Status.NONE && !RpStatusTags.isClientAfk(player) ? alpha : 0;
   }

   @ModifyArg(
      method = {"render(Lnet/snowteb/warriorcats_events/entity/custom/wcat/WCatEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/Font;drawInBatch(Ljava/lang/String;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)I",
         ordinal = 0
      ),
      index = 3
   )
   private int wcesic$colorMorphName(int originalColor) {
      int color = RpStatusTags.getClientColor(CURRENT_PLAYER.get());
      return color == -1 ? originalColor : originalColor & 0xFF000000 | color;
   }

   @Inject(
      method = {"render(Lnet/snowteb/warriorcats_events/entity/custom/wcat/WCatEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      at = {@At("TAIL")}
   )
   private void wcesic$renderMarker(WCatEntity cat, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo callback) {
      Minecraft client = Minecraft.getInstance();
      if (client.player != null && !client.options.hideGui && cat.shouldShowMorphName()) {
         UUID player = cat.getPlayerBoundUuid();
         if (!EMPTY_UUID.equals(player)) {
            Component marker = RpStatusTags.marker(player);
            if (!marker.getString().isEmpty()) {
               pose.pushPose();
               pose.translate(0.0, 1.0 - (cat.isDiscrete() ? 0.07 : 0.0) + (double)visualScale(cat) * 0.5, 0.0);
               pose.mulPose(client.getEntityRenderDispatcher().cameraOrientation());
               pose.scale(-0.01F, -0.01F, 1.0F);
               pose.scale(-2.5F, 2.5F, -1.0F);
               float x = (float)(-client.font.width(marker)) / 2.0F;
               int background = (int)(client.options.getBackgroundOpacity(0.25F) * 255.0F) << 24;
               client.font.drawInBatch(marker, x, -4.5F, -1, false, pose.last().pose(), buffers, DisplayMode.NORMAL, background, light);
               pose.popPose();
            }
         }
      }
   }

   private static float visualScale(WCatEntity cat) {
      if (cat.getSize() >= 0.4F) {
         return cat.getSize();
      } else {
         return switch (cat.getVariant()) {
            case 0, 4, 8, 18, 22, 26, 27, 31, 34, 37, 39, 44, 46, 48, 50 -> 0.8F;
            default -> 1.0F;
            case 3, 11, 12, 23, 24, 29, 33, 36, 40, 42, 45, 49, 52 -> 0.9F;
         };
      }
   }
}
