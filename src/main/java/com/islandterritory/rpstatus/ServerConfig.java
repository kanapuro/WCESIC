package com.islandterritory.rpstatus;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.Builder;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

public final class ServerConfig {
   private static final Builder BUILDER = new Builder();
   public static final BooleanValue REMEMBER_STATUS = BUILDER.comment("Remember IC/OOC status between sessions and server restarts.")
      .define("rememberStatus", true);
   public static final IntValue AFK_COOLDOWN_SECONDS = BUILDER.comment("Seconds after leaving AFK before it can be enabled again. Zero disables the cooldown.")
      .defineInRange("afkCooldownSeconds", 10, 0, 3600);
   public static final ModConfigSpec SPEC = BUILDER.build();

   private ServerConfig() {
   }
}
