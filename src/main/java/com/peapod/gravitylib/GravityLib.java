package com.peapod.gravitylib;

import com.peapod.gravitylib.command.GravityCommands;
import com.peapod.gravitylib.moddatapackloader.GravityLoader;
import com.peapod.gravitylib.moddatapackloader.DataStorage;
import com.peapod.gravitylib.network.GravityNetwork;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

@Mod(GravityLib.MOD_ID)
public final class GravityLib {
    public static final String MOD_ID="g_lib";
    private static final DeferredRegister<SoundEvent> SOUNDS=DeferredRegister.create(Registries.SOUND_EVENT,MOD_ID);
    public static final DeferredHolder<SoundEvent,SoundEvent> WARNING=SOUNDS.register("warning",()->SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(MOD_ID,"warning")));
    public GravityLib(IEventBus bus){
        SOUNDS.register(bus);bus.addListener(GravityNetwork::register);
        GravityCommands.registerArgumentTypes(bus);
        NeoForge.EVENT_BUS.addListener(GravityCommands::register);
        NeoForge.EVENT_BUS.addListener(this::started);
        NeoForge.EVENT_BUS.addListener(this::sync);
        NeoForge.EVENT_BUS.addListener(this::stopped);
    }
    private void started(ServerStartedEvent e){GravityLoader.reload(e.getServer());}
    private void sync(OnDatapackSyncEvent e){
        if(e.getPlayer()==null){GravityLoader.reload(e.getPlayerList().getServer());GravityNetwork.syncAll(e.getPlayerList().getServer());}
        else GravityNetwork.sync(e.getPlayer());
    }
    private void stopped(ServerStoppedEvent e){DataStorage.replaceServer(java.util.Map.of());}
}
