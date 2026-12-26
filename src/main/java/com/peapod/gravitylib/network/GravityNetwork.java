package com.peapod.gravitylib.network;

import com.peapod.gravitylib.moddatapackloader.DataStorage;
import com.peapod.gravitylib.zero.FlightState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.joml.Quaternionf;
import java.util.*;

public final class GravityNetwork {
    private static ResourceLocation id(String name) { return ResourceLocation.fromNamespaceAndPath("g_lib",name); }
    public record Config(Map<ResourceLocation,DataStorage.Settings> settings) implements CustomPacketPayload {
        public static final Type<Config> TYPE = new Type<>(id("config"));
        public static final StreamCodec<FriendlyByteBuf,Config> CODEC = StreamCodec.of((b,p)->{
            b.writeVarInt(p.settings.size()); p.settings.forEach((k,v)->{b.writeResourceLocation(k); b.writeDouble(v.gravity()); b.writeBoolean(v.zeroGravityControl());});
        }, b->{int n=b.readVarInt(); if(n<0||n>65536) throw new IllegalArgumentException("Invalid config count"); Map<ResourceLocation,DataStorage.Settings> m=new HashMap<>(); for(int i=0;i<n;i++)m.put(b.readResourceLocation(),new DataStorage.Settings(b.readDouble(),b.readBoolean())); return new Config(m);});
        public Type<Config> type(){return TYPE;}
    }
    public record Input(ResourceLocation dimension, int sequence, int keys, float x, float y, float z, float w, float headYaw, float headPitch, float yawInput) implements CustomPacketPayload {
        public static final Type<Input> TYPE = new Type<>(id("input"));
        public static final StreamCodec<FriendlyByteBuf, Input> CODEC = StreamCodec.of((b, p) -> {
            b.writeResourceLocation(p.dimension); b.writeVarInt(p.sequence); b.writeByte(p.keys);
            b.writeFloat(p.x); b.writeFloat(p.y); b.writeFloat(p.z); b.writeFloat(p.w);
            b.writeFloat(p.headYaw); b.writeFloat(p.headPitch); b.writeFloat(p.yawInput);
        }, b -> new Input(b.readResourceLocation(), b.readVarInt(), b.readUnsignedByte(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat()));
        public Type<Input> type() { return TYPE; }
    }
    public record Pose(int entity, int sequence, float x, float y, float z, float w, float headYaw, float headPitch, Vec3 position, Vec3 momentum) implements CustomPacketPayload {
        public static final Type<Pose> TYPE = new Type<>(id("pose"));
        public static final StreamCodec<FriendlyByteBuf, Pose> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.entity); b.writeVarInt(p.sequence);
            b.writeFloat(p.x); b.writeFloat(p.y); b.writeFloat(p.z); b.writeFloat(p.w);
            b.writeFloat(p.headYaw); b.writeFloat(p.headPitch);
            b.writeVec3(p.position); b.writeVec3(p.momentum);
        }, b -> new Pose(b.readVarInt(), b.readVarInt(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readVec3(), b.readVec3()));
        public Type<Pose> type() { return TYPE; }
    }
    public static void register(RegisterPayloadHandlersEvent e){
        var r = e.registrar("5");
        r.playToClient(Config.TYPE, Config.CODEC, (p, c) -> DataStorage.replaceClient(p.settings));
        r.playToServer(Input.TYPE, Input.CODEC, (p, c) -> {
            if (!(c.player() instanceof ServerPlayer player) || !FlightState.active(player)
                || !player.level().dimension().location().equals(p.dimension)) return;
            Quaternionf q = new Quaternionf(p.x, p.y, p.z, p.w);
            float norm = q.lengthSquared();
            if (Float.isFinite(norm) && norm > .5f && norm < 1.5f
                && Math.abs(p.headYaw) <= 90 && Math.abs(p.headPitch) <= 90
                && Math.abs(p.yawInput) <= (float)(2 * Math.PI)) {
                FlightState.of(player).enqueue(p.sequence, p.keys & 63, q.normalize(), p.headYaw, p.headPitch, p.yawInput);
            }
        });
        r.playToClient(Pose.TYPE, Pose.CODEC, (p, c) -> {
            if (!(c.player().level().getEntity(p.entity) instanceof Player player) || !FlightState.active(player)) return;
            FlightState state = FlightState.of(player);
            if (player.isLocalPlayer()) state.confirm(player, p.sequence, new Quaternionf(p.x, p.y, p.z, p.w), p.position, p.momentum);
            else if (FlightState.oriented(player)) {
                state.rotation.set(p.x, p.y, p.z, p.w);
                state.head.remote(p.headYaw, p.headPitch);
                state.initialized = true;
            }
        });
    }
    public static void sync(ServerPlayer player){PacketDistributor.sendToPlayer(player,new Config(DataStorage.server()));}
    public static void syncAll(MinecraftServer server){server.getPlayerList().getPlayers().forEach(GravityNetwork::sync);}
    public static void sendInput(Player p, FlightState.Frame frame) {
        Quaternionf q = frame.rotation();
        PacketDistributor.sendToServer(new Input(p.level().dimension().location(), frame.sequence(), frame.keys(),
            q.x, q.y, q.z, q.w, frame.headYaw(), frame.headPitch(), frame.yawInput()));
    }
    public static void sendPose(ServerPlayer p, int sequence) {
        FlightState state = FlightState.of(p);
        Quaternionf q = state.orientation(p);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Pose(p.getId(), sequence, q.x, q.y, q.z, q.w, state.head.yaw(0), state.head.pitch(0), p.position(), state.momentum));
    }
}
