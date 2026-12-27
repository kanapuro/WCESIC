package com.islandterritory.rpstatus.mixin;

import com.islandterritory.rpstatus.ClientRpStatusRenderer;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({KeyboardHandler.class})
public abstract class KeyboardHandlerMixin {
   @Inject(
      method = {"keyPress"},
      at = {@At("HEAD")}
   )
   private void onKey(long window, int key, int scanCode, int action, int modifiers, CallbackInfo ci) {
      if (window == Minecraft.getInstance().getWindow().getWindow() && (action == 1 || action == 2)) {
         ClientRpStatusRenderer.sendActivity();
      }
   }
}
