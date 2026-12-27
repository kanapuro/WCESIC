package com.islandterritory.rpstatus.mixin;

import com.islandterritory.rpstatus.RpStatusTags;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.ClientHooks;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({EntityRenderer.class})
public abstract class EntityRendererMixin<T extends Entity> {
   @Shadow
   protected EntityRenderDispatcher entityRenderDispatcher;

   @Shadow
   public abstract Font getFont();

   @ModifyVariable(
      method = {"renderNameTag"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0
   )
   private Component wcesic$colorName(Component name, T entity) {
      if (entity instanceof Player player) {
         int color = RpStatusTags.getClientColor(player.getUUID());
         return (Component)(color == -1 ? name : name.copy().withColor(color));
      } else {
         return name;
      }
   }

   @Inject(
      method = {"renderNameTag"},
      at = {@At("HEAD")}
   )
   private void wcesic$renderStatusAboveNameplate(
      T entity, Component name, PoseStack poseStack, MultiBufferSource buffers, int packedLight, float partialTick, CallbackInfo callback
   ) {
      if (entity instanceof Player player) {
         Component marker = RpStatusTags.marker(player.getUUID());
         if (!marker.getString().isEmpty()) {
            double distanceSquared = this.entityRenderDispatcher.distanceToSqr(entity);
            if (ClientHooks.isNameplateInRenderDistance(entity, distanceSquared)) {
               Vec3 attachment = entity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, entity.getViewYRot(partialTick));
               if (attachment != null) {
                  boolean seeThrough = !entity.isDiscrete();
                  int nameOffset = "deadmau5".equals(name.getString()) ? -10 : 0;
                  poseStack.pushPose();
                  poseStack.translate(attachment.x, attachment.y + 0.5, attachment.z);
                  poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
                  poseStack.scale(0.025F, -0.025F, 0.025F);
                  Matrix4f pose = poseStack.last().pose();
                  Font font = this.getFont();
                  float x = (float)(-font.width(marker) / 2);
                  float y = (float)nameOffset - 10.0F;
                  float opacity = Minecraft.getInstance().options.getBackgroundOpacity(0.25F);
                  int backgroundColor = (int)(opacity * 255.0F) << 24;
                  font.drawInBatch(
                     marker, x, y, 553648127, false, pose, buffers, seeThrough ? DisplayMode.SEE_THROUGH : DisplayMode.NORMAL, backgroundColor, packedLight
                  );
                  if (seeThrough) {
                     font.drawInBatch(marker, x, y, -1, false, pose, buffers, DisplayMode.NORMAL, 0, packedLight);
                  }

                  poseStack.popPose();
               }
            }
         }
      }
   }
}
