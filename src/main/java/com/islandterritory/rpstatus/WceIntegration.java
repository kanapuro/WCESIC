package com.islandterritory.rpstatus;

import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.snowteb.warriorcats_events.attachments.ModAttachments;
import net.snowteb.warriorcats_events.attachments.WCEPlayerData;
import net.snowteb.warriorcats_events.clan.ClanData;
import net.snowteb.warriorcats_events.clan.ClanData.Clan;
import net.snowteb.warriorcats_events.clan.ClanData.ClanPermissions;
import net.snowteb.warriorcats_events.clan.ClanData.ClanPlayerRank;

final class WceIntegration {
   private WceIntegration() {
   }

   static int clanColor(ServerPlayer player) {
      WCEPlayerData data = (WCEPlayerData)player.getData(ModAttachments.PLAYER_WCE_DATA);
      Clan clan = ClanData.get(player.server.overworld()).getClan(data.getCurrentClanUUID());
      return clan == null ? -1 : clan.color;
   }

   static int setLeader(CommandSourceStack source, ServerPlayer player) {
      WCEPlayerData playerData = (WCEPlayerData)player.getData(ModAttachments.PLAYER_WCE_DATA);
      ClanData data = ClanData.get(source.getServer().overworld());
      Clan clan = data.getClan(playerData.getCurrentClanUUID());
      if (clan != null && clan.members.containsKey(player.getUUID()) && clan.memberPerms.containsKey(player.getUUID())) {
         for (Entry<UUID, ClanPlayerRank> entry : clan.members.entrySet()) {
            if (entry.getValue() == ClanPlayerRank.LEADER) {
               data.changeMemberRank(entry.getKey(), clan.clanUUID, ClanPlayerRank.WARRIOR);
            }
         }

         for (Entry<UUID, ClanPermissions> entryx : clan.memberPerms.entrySet()) {
            if (entryx.getValue() == ClanPermissions.OWNER) {
               data.changeMemberPermissions(entryx.getKey(), clan.clanUUID, ClanPermissions.MEMBER);
            }
         }

         data.changeMemberRank(player, clan.clanUUID, ClanPlayerRank.LEADER);
         data.changeMemberPermissions(player, clan.clanUUID, ClanPermissions.OWNER);
         clan.leaderName = playerData.getMorphName();
         data.setDirty();
         source.sendSuccess(() -> Component.literal("Transferred " + clan.name + " leadership to " + player.getGameProfile().getName() + "."), true);

         for (UUID memberId : clan.members.keySet()) {
            ServerPlayer member = source.getServer().getPlayerList().getPlayer(memberId);
            if (member != null) {
               member.sendSystemMessage(
                  Component.translatable(
                     "clan.new_leader_announce", new Object[]{Component.literal(clan.leaderName), Component.literal(clan.name).withColor(clan.color)}
                  )
               );
            }
         }

         return 1;
      } else {
         source.sendFailure(Component.literal("That player must already belong to a WCE clan."));
         return 0;
      }
   }
}
