package com.islandterritory.rpstatus;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig.Type;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.TabListNameFormat;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@Mod("wcesic")
public final class RpStatusTags {
   public static final String MOD_ID = "wcesic";
   private static final String STATUS_KEY = "wcesic_status";
   private static final Map<UUID, State> SERVER_STATES = new ConcurrentHashMap<>();
   private static final Map<UUID, State> CLIENT_STATES = new ConcurrentHashMap<>();
   private static final Map<UUID, Integer> AFK_COOLDOWNS = new ConcurrentHashMap<>();
   private static final State EMPTY = new State(Status.NONE, false, -1);

   public RpStatusTags(IEventBus modBus, ModContainer container) {
      container.registerConfig(Type.SERVER, ServerConfig.SPEC);
      modBus.addListener(this::registerPayloads);
      NeoForge.EVENT_BUS.addListener(this::registerCommands);
      NeoForge.EVENT_BUS.addListener(this::onLogin);
      NeoForge.EVENT_BUS.addListener(this::onLogout);
      NeoForge.EVENT_BUS.addListener(this::onClone);
      NeoForge.EVENT_BUS.addListener(this::onTick);
      NeoForge.EVENT_BUS.addListener(this::onDamage);
      NeoForge.EVENT_BUS.addListener(this::formatTabName);
      NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
         SERVER_STATES.clear();
         AFK_COOLDOWNS.clear();
      });
   }

   public static Status getClientStatus(UUID id) {
      return CLIENT_STATES.getOrDefault(id, EMPTY).status();
   }

   public static Status getServerStatus(UUID id) {
      return SERVER_STATES.getOrDefault(id, EMPTY).status();
   }

   public static boolean isServerAfk(UUID id) {
      return SERVER_STATES.getOrDefault(id, EMPTY).afk();
   }

   public static boolean isClientAfk(UUID id) {
      return CLIENT_STATES.getOrDefault(id, EMPTY).afk();
   }

   public static int getClientColor(UUID id) {
      return CLIENT_STATES.getOrDefault(id, EMPTY).color();
   }

   public static void clearClientStates() {
      CLIENT_STATES.clear();
   }

   public static Component marker(UUID id) {
      State state = CLIENT_STATES.getOrDefault(id, EMPTY);
      MutableComponent marker = Component.empty();
      if (state.afk()) {
         marker.append(Component.literal("[AFK]").withColor(11184810));
      }

      if (state.status() != Status.NONE) {
         if (state.afk()) {
            marker.append(" ");
         }

         marker.append(Component.literal(state.status().label()).withColor(state.status().color()));
      }

      return marker;
   }

   public static Component prefixServerName(UUID id, Component name) {
      State state = SERVER_STATES.getOrDefault(id, EMPTY);
      MutableComponent result = Component.empty();
      if (state.afk()) {
         result.append(Component.literal("[AFK] ").withColor(11184810));
      }

      if (state.status() != Status.NONE) {
         result.append(Component.literal(state.status().label() + " ").withColor(state.status().color()));
      }

      Component coloredName = state.color() == -1 ? name.copy() : name.copy().withColor(state.color());
      return result.append(coloredName);
   }

   private void registerPayloads(RegisterPayloadHandlersEvent event) {
      PayloadRegistrar registrar = event.registrar("1.1.2");
      registrar.playToServer(
         ActivityPayload.TYPE,
         ActivityPayload.CODEC,
         (payload, context) -> context.enqueueWork(() -> endAfk((ServerPlayer)context.player()))
      );
      registrar.playToClient(StatusPayload.TYPE, StatusPayload.CODEC, (payload, context) -> context.enqueueWork(() -> {
            if (payload.state().equals(EMPTY)) {
               CLIENT_STATES.remove(payload.playerId());
            } else {
               CLIENT_STATES.put(payload.playerId(), payload.state());
            }
         }));
   }

   private void registerCommands(RegisterCommandsEvent event) {
      CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
      dispatcher.register(Commands.literal("wce")
         .then(Commands.literal("clan")
            .then(Commands.literal("adminSetLeader")
               .requires(source -> source.hasPermission(3))
               .then(Commands.argument("player", EntityArgument.player())
                  .executes(ctx -> WceIntegration.setLeader(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))));
      dispatcher.register(Commands.literal("ic").executes(ctx -> setStatus(ctx.getSource(), Status.IC)));
      dispatcher.register(Commands.literal("ooc").executes(ctx -> setStatus(ctx.getSource(), Status.OOC)));
      dispatcher.register(Commands.literal("rpstatus")
         .then(Commands.literal("off").executes(ctx -> setStatus(ctx.getSource(), Status.NONE)))
         .then(Commands.literal("clear").executes(ctx -> setStatus(ctx.getSource(), Status.NONE))));
      dispatcher.register(Commands.literal("afk")
         .executes(ctx -> setAfk(ctx.getSource(), null))
         .then(Commands.literal("on").executes(ctx -> setAfk(ctx.getSource(), true)))
         .then(Commands.literal("off").executes(ctx -> setAfk(ctx.getSource(), false))));
   }

   private int setStatus(CommandSourceStack source, Status status) throws CommandSyntaxException {
      ServerPlayer player = source.getPlayerOrException();
      State previous = SERVER_STATES.getOrDefault(player.getUUID(), EMPTY);
      if (ServerConfig.REMEMBER_STATUS.get()) {
         player.getPersistentData().putByte(STATUS_KEY, status.id);
      } else {
         player.getPersistentData().remove(STATUS_KEY);
      }

      update(player, new State(status, previous.afk(), previous.color()));
      source.sendSuccess(
         () -> Component.literal(status == Status.NONE ? "WCESIC status cleared." : "WCESIC status set to " + status.label() + "."), false
      );
      return 1;
   }

   private int setAfk(CommandSourceStack source, Boolean requested) throws CommandSyntaxException {
      ServerPlayer player = source.getPlayerOrException();
      State previous = SERVER_STATES.getOrDefault(player.getUUID(), EMPTY);
      boolean afk = requested == null ? !previous.afk() : requested;
      if (afk && !previous.afk()) {
         int remaining = AFK_COOLDOWNS.getOrDefault(player.getUUID(), 0) - player.server.getTickCount();
         if (remaining > 0) {
            source.sendFailure(Component.literal("Wait " + (remaining + 19) / 20 + " seconds before going AFK again."));
            return 0;
         }
      }

      if (!afk && previous.afk()) {
         startCooldown(player);
      }

      update(player, new State(previous.status(), afk, previous.color()));
      source.sendSuccess(() -> Component.literal(afk ? "You are now AFK." : "You are no longer AFK."), false);
      return 1;
   }

   public static void endAfk(ServerPlayer player) {
      State previous = SERVER_STATES.getOrDefault(player.getUUID(), EMPTY);
      if (previous.afk()) {
         startCooldown(player);
         update(player, new State(previous.status(), false, previous.color()));
         player.sendSystemMessage(Component.literal("You are no longer AFK."));
      }
   }

   private static void startCooldown(ServerPlayer player) {
      AFK_COOLDOWNS.put(player.getUUID(), player.server.getTickCount() + ServerConfig.AFK_COOLDOWN_SECONDS.get() * 20);
   }

   private void onLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         Status status = ServerConfig.REMEMBER_STATUS.get()
            ? Status.byId(player.getPersistentData().getByte(STATUS_KEY))
            : Status.NONE;
         update(player, new State(status, false, clanColor(player)));

         for (Entry<UUID, State> entry : SERVER_STATES.entrySet()) {
            PacketDistributor.sendToPlayer(player, new StatusPayload(entry.getKey(), entry.getValue()));
         }
      }
   }

   private void onLogout(PlayerLoggedOutEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         if (isServerAfk(player.getUUID())) {
            startCooldown(player);
         }

         SERVER_STATES.remove(player.getUUID());
         PacketDistributor.sendToAllPlayers(new StatusPayload(player.getUUID(), EMPTY));
      }
   }

   private void onClone(Clone event) {
      if (ServerConfig.REMEMBER_STATUS.get()) {
         event.getEntity().getPersistentData().putByte(STATUS_KEY, event.getOriginal().getPersistentData().getByte(STATUS_KEY));
      }

      State previous = SERVER_STATES.getOrDefault(event.getEntity().getUUID(), EMPTY);
      if (event.getEntity() instanceof ServerPlayer player) {
         if (previous.afk()) {
            startCooldown(player);
         }

         update(player, new State(previous.status(), false, clanColor(player)));
      }
   }

   private void onTick(Post event) {
      if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0) {
         State previous = SERVER_STATES.getOrDefault(player.getUUID(), EMPTY);
         State next = new State(previous.status(), previous.afk(), clanColor(player));
         if (!next.equals(previous)) {
            update(player, next);
         }

         player.refreshTabListName();
         return;
      }
   }

   private void onDamage(LivingIncomingDamageEvent event) {
      if (event.getEntity() instanceof ServerPlayer player && SERVER_STATES.getOrDefault(player.getUUID(), EMPTY).afk()) {
         event.setCanceled(true);
      }
   }

   private void formatTabName(TabListNameFormat event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         event.setDisplayName(ChatType.bind(ChatType.CHAT, player).name());
      }
   }

   private static int clanColor(ServerPlayer player) {
      return WceIntegration.clanColor(player);
   }

   private static void update(ServerPlayer player, State state) {
      SERVER_STATES.put(player.getUUID(), state);
      PacketDistributor.sendToAllPlayers(new StatusPayload(player.getUUID(), state));
      player.refreshTabListName();
   }

   public record ActivityPayload() implements CustomPacketPayload {
      public static final ActivityPayload INSTANCE = new ActivityPayload();
      static final CustomPacketPayload.Type<ActivityPayload> TYPE = new CustomPacketPayload.Type<>(
         ResourceLocation.fromNamespaceAndPath("wcesic", "activity")
      );
      static final StreamCodec<RegistryFriendlyByteBuf, ActivityPayload> CODEC = StreamCodec.unit(INSTANCE);

      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   private record State(Status status, boolean afk, int color) {
   }

   public enum Status {
      NONE(0, "", 16777215),
      IC(1, "[IC]", 5635925),
      OOC(2, "[OOC]", 16733525);

      private final byte id;
      private final String label;
      private final int color;

      private Status(int id, String label, int color) {
         this.id = (byte)id;
         this.label = label;
         this.color = color;
      }

      public String label() {
         return this.label;
      }

      public int color() {
         return this.color;
      }

      static Status byId(byte id) {
         for (Status status : values()) {
            if (status.id == id) {
               return status;
            }
         }

         return NONE;
      }
   }

   private record StatusPayload(UUID playerId, State state) implements CustomPacketPayload {
      static final CustomPacketPayload.Type<StatusPayload> TYPE = new CustomPacketPayload.Type<>(
         ResourceLocation.fromNamespaceAndPath("wcesic", "status")
      );
      static final StreamCodec<RegistryFriendlyByteBuf, StatusPayload> CODEC = StreamCodec.of(
         StatusPayload::write, StatusPayload::new
      );

      private StatusPayload(RegistryFriendlyByteBuf buffer) {
         this(buffer.readUUID(), new State(Status.byId(buffer.readByte()), buffer.readBoolean(), buffer.readInt()));
      }

      private static void write(RegistryFriendlyByteBuf buffer, StatusPayload payload) {
         buffer.writeUUID(payload.playerId());
         buffer.writeByte(payload.state().status().id);
         buffer.writeBoolean(payload.state().afk());
         buffer.writeInt(payload.state().color());
      }

      public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }
}
