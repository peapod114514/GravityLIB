package com.peapod.gravitylib.zero;

import com.peapod.gravitylib.moddatapackloader.DataStorage;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.lwjgl.glfw.GLFW;
import com.peapod.gravitylib.warning.WarningScreen;

@EventBusSubscriber(modid="g_lib",value=Dist.CLIENT)
public final class ClientFlight {
    public static final KeyMapping ROLL_LOCK=new KeyMapping("g.lib.option.z.lock",GLFW.GLFW_KEY_R,"g.lib.option.category");
    public static final KeyMapping CAMERA_ROTATE=new KeyMapping("g.lib.option.camera.rotate",GLFW.GLFW_KEY_LEFT_ALT,"g.lib.option.category");
    @EventBusSubscriber(modid="g_lib",value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        @SubscribeEvent public static void registerKeys(RegisterKeyMappingsEvent e){e.register(ROLL_LOCK);e.register(CAMERA_ROTATE);}
    }
    @SubscribeEvent public static void logout(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e){DataStorage.replaceClient(java.util.Map.of());}
    @SubscribeEvent public static void tick(ClientTickEvent.Pre e){
        Minecraft mc=Minecraft.getInstance();
        WarningScreen.maybeOpen(mc);
        LocalPlayer p=mc.player;
        if(p==null)return;
        if(!FlightState.active(p)){FlightState.of(p).reset();return;}
        if (FlightState.oriented(p)) {
            FlightState state = FlightState.of(p);
            state.head.tick(mc.screen == null && CAMERA_ROTATE.isDown(), state.orientation(p));
        }
        int keys=0;
        if(mc.screen==null){var o=mc.options;keys=(o.keyUp.isDown()?1:0)|(o.keyDown.isDown()?2:0)|(o.keyLeft.isDown()?4:0)|(o.keyRight.isDown()?8:0)|(o.keyJump.isDown()?16:0)|(o.keyShift.isDown()?32:0);}
        FlightState.of(p).keys=keys;
    }
}
