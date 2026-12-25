package com.peapod.gravitylib.warning;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.peapod.gravitylib.GravityLib;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.fml.loading.FMLPaths;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class WarningScreen extends Screen {
    private static boolean checked;
    private final Screen parent;
    private final List<FormattedCharSequence> lines=new ArrayList<>();
    private SimpleSoundInstance sound;
    private WarningScreen(Screen parent){super(Component.literal("Warning!!!"));this.parent=parent;}
    private static Path file(){return FMLPaths.CONFIGDIR.get().resolve("glib_warning.json");}
    private static void save(boolean remind) throws java.io.IOException {
        Path path=file();Files.createDirectories(path.getParent());
        Files.writeString(path,"{\n  \"reminding\": "+remind+"\n}\n");
    }
    public static void maybeOpen(Minecraft mc){
        if(checked||!(mc.screen instanceof TitleScreen))return;
        checked=true;
        boolean remind=true;
        try{
            if(!Files.exists(file()))save(true);
            else {JsonObject json=JsonParser.parseString(Files.readString(file())).getAsJsonObject();remind=!json.has("reminding")||!json.get("reminding").isJsonPrimitive()||!json.getAsJsonPrimitive("reminding").isBoolean()||json.get("reminding").getAsBoolean();}
        }catch(Exception e){LogUtils.getLogger().warn("Could not read Gravity LIB warning configuration",e);}
        if (remind) mc.setScreen(new WarningScreen(mc.screen));
    }
    private long firstFrame = -1;
    @Override public void tick() {
        if (firstFrame >= 0 && sound == null && minecraft.screen == this
            && net.minecraft.Util.getMillis() - firstFrame >= 830) {
            sound = SimpleSoundInstance.forUI(GravityLib.WARNING.get(), 1);
            minecraft.getSoundManager().play(sound);
        }
    }
    @Override public void removed() {
        if (sound != null) minecraft.getSoundManager().stop(sound);
        super.removed();
    }
    @Override protected void init(){
        lines.clear();int textWidth=Math.max(80,width-32);
        for(int i=1;i<=5;i++)lines.addAll(font.split(Component.translatable("g.lib.warning.text.main.t"+i),textWidth));
        int w=Math.min(210,(width-28)/2), y=height-32;
        addRenderableWidget(Button.builder(Component.translatable("g.lib.warning.text.reminding"),b->finish(true)).bounds(width/2-w-4,y,w,20).build());
        addRenderableWidget(Button.builder(Component.translatable("g.lib.warning.text.confirm"),b->finish(false)).bounds(width/2+4,y,w,20).build());
    }
    private void finish(boolean never){
        if (never) {
            try{save(false);}catch(Exception e){LogUtils.getLogger().error("Could not save Gravity LIB warning configuration",e);}
        }
        minecraft.setScreen(parent);
    }
    @Override public boolean shouldCloseOnEsc(){return false;}
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial){
        g.fill(0,0,width,height,0xff17191d);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        super.render(g,mx,my,partial);
        if (firstFrame < 0) firstFrame = net.minecraft.Util.getMillis();
        g.drawCenteredString(font,title,width/2,16,0xffff4444);
        int step=Math.min(14,Math.max(9,(height-70)/Math.max(1,lines.size())));
        int y=Math.max(32,(height-30-lines.size()*step)/2);
        for(var line:lines){g.drawCenteredString(font,line,width/2,y,0xffeeeeee);y+=step;}
    }
}
