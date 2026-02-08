package com.krystal.config;

import com.google.gson.*;
import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import com.krystal.modules.combat.*;
import com.krystal.modules.misc.*;
import com.krystal.modules.main.*;
import com.krystal.modules.render.*;
import com.krystal.modules.client.*;
import net.fabricmc.loader.api.FabricLoader;
import java.awt.Color;
import java.io.*;
import java.nio.file.*;

public class ConfigManager {
    private static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir().resolve("krystal");
    private static final Path CONFIG_FILE = CONFIG_DIR.resolve("config.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static void save() {
        try {
            Files.createDirectories(CONFIG_DIR);
            JsonObject root = new JsonObject();
            JsonArray modules = new JsonArray();

            for (Module m : KrystalClient.INSTANCE.getModuleManager().getModules()) {
                JsonObject mod = new JsonObject();
                mod.addProperty("name", m.getName());
                mod.addProperty("enabled", m.isEnabled());
                mod.addProperty("keybind", m.keybind);
                mod.addProperty("r", m.getColor().getRed());
                mod.addProperty("g", m.getColor().getGreen());
                mod.addProperty("b", m.getColor().getBlue());
                mod.addProperty("alpha", m.alpha);
                mod.addProperty("renderMode", m.renderMode);
                mod.addProperty("notifyMode", m.notifyMode);

                if (m instanceof StorageESP e) {
                    mod.addProperty("chests", e.showChests); mod.addProperty("enderChests", e.showEnderChests);
                    mod.addProperty("shulkers", e.showShulkers); mod.addProperty("barrels", e.showBarrels);
                    mod.addProperty("hoppers", e.showHoppers); mod.addProperty("tracers", e.showTracers);
                } else if (m instanceof PlayerESP e) {
                    mod.addProperty("box", e.showBox); mod.addProperty("tracers", e.showTracers);
                } else if (m instanceof SuspiciousESP e) {
                    mod.addProperty("trader", e.showWanderingTrader); mod.addProperty("llamas", e.showLlamas);
                    mod.addProperty("tracers", e.showTracers);
                } else if (m instanceof BeehiveESP e) {
                    mod.addProperty("tracers", e.showTracers);
                } else if (m instanceof AmethystESP e) {
                    mod.addProperty("clusters", e.showClusters); mod.addProperty("budding", e.showBuddingAmethyst);
                    mod.addProperty("tracers", e.showTracers);
                } else if (m instanceof BlockESP e) {
                    mod.addProperty("tracers", e.showTracers);
                    JsonArray blocks = new JsonArray();
                    for (String block : e.getEnabledBlocks()) blocks.add(block);
                    mod.add("enabledBlocks", blocks);
                } else if (m instanceof ChunkBot e) {
                    mod.addProperty("tracers", e.showTracers); mod.addProperty("scanSpeed", e.scanSpeed);
                } else if (m instanceof HUD e) {
                    mod.addProperty("coords", e.showCoordinates); mod.addProperty("direction", e.showDirection);
                    mod.addProperty("fps", e.showFPS); mod.addProperty("modules", e.showModules);
                    mod.addProperty("hudR", e.hudColor.getRed()); mod.addProperty("hudG", e.hudColor.getGreen());
                    mod.addProperty("hudB", e.hudColor.getBlue());
                } else if (m instanceof Theme) {
                    mod.addProperty("rainbow", Theme.rainbow); mod.addProperty("breathing", Theme.rainbowBreathing);
                    mod.addProperty("speed", Theme.rainbowSpeed); mod.addProperty("preset", Theme.currentPreset);
                    mod.addProperty("themeMode", Theme.themeMode);
                } else if (m instanceof Freecam) {
                    mod.addProperty("speed", Freecam.speed);
                } else if (m instanceof AutoTotem e) {
                    mod.addProperty("speed", e.speed);
                } else if (m instanceof KeyPearl e) {
                    mod.addProperty("keyCode", e.keyCode); mod.addProperty("delay", e.switchBackDelay);
                } else if (m instanceof CrystalOptimizer e) {
                    mod.addProperty("activateKey", e.activateKey); mod.addProperty("autoBreak", e.autoBreak);
                    mod.addProperty("autoPlace", e.autoPlace); mod.addProperty("placeDelay", e.placeDelay);
                    mod.addProperty("breakDelay", e.breakDelay); mod.addProperty("placeRange", e.placeRange);
                    mod.addProperty("breakRange", e.breakRange); mod.addProperty("antiSuicide", e.antiSuicide);
                    mod.addProperty("minHealth", e.minHealth);
                } else if (m instanceof PVPTweaks) {
                    mod.addProperty("noParticles", PVPTweaks.noParticles); mod.addProperty("noCameraShake", PVPTweaks.noCameraShake);
                    mod.addProperty("noFireOverlay", PVPTweaks.noFireOverlay); mod.addProperty("noBobbing", PVPTweaks.noBobbing);
                    mod.addProperty("lowFire", PVPTweaks.lowFire);
                } else if (m instanceof Custom) {
                    mod.addProperty("trailEnabled", Custom.trailEnabled); mod.addProperty("trailLength", Custom.trailLength);
                    mod.addProperty("trailR", Custom.trailR); mod.addProperty("trailG", Custom.trailG);
                    mod.addProperty("trailB", Custom.trailB); mod.addProperty("trailThickness", Custom.trailThickness);
                    mod.addProperty("trailFade", Custom.trailFade); mod.addProperty("trailRainbow", Custom.trailRainbow);
                    mod.addProperty("jumpESP", Custom.jumpESP); mod.addProperty("jumpR", Custom.jumpR);
                    mod.addProperty("jumpG", Custom.jumpG); mod.addProperty("jumpB", Custom.jumpB);
                    mod.addProperty("jumpSize", Custom.jumpSize);
                    mod.addProperty("roninHat", Custom.roninHat); mod.addProperty("roninR", Custom.roninR);
                    mod.addProperty("roninG", Custom.roninG); mod.addProperty("roninB", Custom.roninB);
                } else if (m instanceof KrystalPlus) {
                    mod.addProperty("guiR", GuiModule.guiColorR); mod.addProperty("guiG", GuiModule.guiColorG);
                    mod.addProperty("guiB", GuiModule.guiColorB);
                } else if (m instanceof AutoArmor e) {
                    mod.addProperty("equipDelay", e.equipDelay);
                } else if (m instanceof TargetHUD) {
                    mod.addProperty("showArmor", TargetHUD.showArmor); mod.addProperty("showHeldItem", TargetHUD.showHeldItem);
                } else if (m instanceof HandView) {
                    mod.addProperty("scaleX", HandView.scaleX); mod.addProperty("scaleY", HandView.scaleY);
                    mod.addProperty("scaleZ", HandView.scaleZ); mod.addProperty("posX", HandView.posX);
                    mod.addProperty("posY", HandView.posY); mod.addProperty("posZ", HandView.posZ);
                    mod.addProperty("swingSpeed", HandView.swingSpeed);
                } else if (m instanceof SoundESP) {
                    mod.addProperty("footsteps", SoundESP.showFootsteps); mod.addProperty("explosions", SoundESP.showExplosions);
                    mod.addProperty("chests", SoundESP.showChests);
                } else if (m instanceof KillEffects) {
                    mod.addProperty("effectType", KillEffects.effectType);
                } else if (m instanceof PlayerTrails) {
                    mod.addProperty("trailLen", PlayerTrails.trailLength); mod.addProperty("trailFade", PlayerTrails.trailFade);
                    mod.addProperty("ptR", PlayerTrails.trailR); mod.addProperty("ptG", PlayerTrails.trailG);
                    mod.addProperty("ptB", PlayerTrails.trailB);
                } else if (m instanceof Waypoints) {
                    mod.addProperty("showBeam", Waypoints.showBeam); mod.addProperty("showDist", Waypoints.showDistance);
                    JsonArray wps = new JsonArray();
                    for (Waypoints.Waypoint wp : Waypoints.waypoints) {
                        JsonObject wo = new JsonObject();
                        wo.addProperty("name", wp.name); wo.addProperty("x", wp.x);
                        wo.addProperty("y", wp.y); wo.addProperty("z", wp.z);
                        wo.addProperty("r", wp.r); wo.addProperty("g", wp.g); wo.addProperty("b", wp.b);
                        wps.add(wo);
                    }
                    mod.add("waypoints", wps);
                } else if (m instanceof HitboxExpander) {
                    mod.addProperty("expandSize", HitboxExpander.expandSize);
                    mod.addProperty("showHitbox", HitboxExpander.showHitbox);
                } else if (m instanceof FakePlayer) {
                    mod.addProperty("showHitbox", FakePlayer.showHitbox);
                } else if (m instanceof MusicPlayer) {
                    mod.addProperty("currentTrack", MusicPlayer.currentTrack);
                    mod.addProperty("bpm", MusicPlayer.bpm);
                    mod.addProperty("spotifyMode", MusicPlayer.spotifyMode);
                    mod.addProperty("checkInterval", MusicPlayer.checkInterval);
                    mod.addProperty("volume", MusicPlayer.volume);
                } else if (m instanceof RadarHUD) {
                    mod.addProperty("radarSize", RadarHUD.radarSize);
                    mod.addProperty("radarRange", RadarHUD.radarRange);
                    mod.addProperty("showMobs", RadarHUD.showMobs);
                } else if (m instanceof BlockHighlight) {
                    mod.addProperty("rainbow", BlockHighlight.rainbow);
                    mod.addProperty("hlR", BlockHighlight.hlR); mod.addProperty("hlG", BlockHighlight.hlG);
                    mod.addProperty("hlB", BlockHighlight.hlB);
                } else if (m instanceof LootBeam) {
                    mod.addProperty("rareOnly", LootBeam.rareOnly);
                } else if (m instanceof TNTTimer) {
                    mod.addProperty("showCrystals", TNTTimer.showCrystals);
                } else if (m instanceof NameTags) {
                    mod.addProperty("ntHealth", NameTags.showHealth);
                    mod.addProperty("ntArmor", NameTags.showArmor);
                    mod.addProperty("ntDist", NameTags.showDistance);
                    mod.addProperty("ntPops", NameTags.showPops);
                    mod.addProperty("ntItems", NameTags.showItems);
                    mod.addProperty("ntScale", (int)(NameTags.nameScale * 10));
                } else if (m instanceof DeathCoords) {
                    mod.addProperty("dcWaypoint", DeathCoords.autoWaypoint);
                    mod.addProperty("dcChat", DeathCoords.chatMessage);
                } else if (m instanceof AimLock al) {
                    mod.addProperty("smoothness", AimLock.smoothness);
                    mod.addProperty("holdMode", AimLock.holdMode);
                    mod.addProperty("range", AimLock.range);
                    mod.addProperty("targetPlayers", AimLock.targetPlayers);
                    mod.addProperty("visibleOnly", AimLock.visibleOnly);
                    mod.addProperty("aimKey", al.getAimKey());
                } else if (m instanceof DoubleAnchor) {
                    mod.addProperty("autoMode", DoubleAnchor.autoMode);
                    mod.addProperty("placeRange", DoubleAnchor.placeRange);
                    mod.addProperty("delay", DoubleAnchor.delay);
                } else if (m instanceof FPSBooster) {
                    mod.addProperty("reduceParticles", FPSBooster.reduceParticles);
                    mod.addProperty("disableAnimations", FPSBooster.disableAnimations);
                    mod.addProperty("limitEntities", FPSBooster.limitEntities);
                    mod.addProperty("fastChunkLoading", FPSBooster.fastChunkLoading);
                    mod.addProperty("reduceClouds", FPSBooster.reduceClouds);
                }

                modules.add(mod);
            }

            root.add("modules", modules);
            Files.writeString(CONFIG_FILE, GSON.toJson(root));
        } catch (Exception e) {
            System.err.println("Failed to save config: " + e.getMessage());
        }
    }

    public static void load() {
        try {
            if (!Files.exists(CONFIG_FILE)) return;
            String json = Files.readString(CONFIG_FILE);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            JsonArray modules = root.getAsJsonArray("modules");

            for (JsonElement elem : modules) {
                JsonObject mod = elem.getAsJsonObject();
                String name = mod.get("name").getAsString();
                if (name.equals("Chunk Scanner")) name = "ChunkBot";

                for (Module m : KrystalClient.INSTANCE.getModuleManager().getModules()) {
                    if (m.getName().equals(name)) {
                        if (mod.has("enabled") && mod.get("enabled").getAsBoolean()) m.setEnabled(true);
                        if (mod.has("keybind")) m.keybind = mod.get("keybind").getAsInt();
                        if (mod.has("r") && mod.has("g") && mod.has("b"))
                            m.setColor(new Color(mod.get("r").getAsInt(), mod.get("g").getAsInt(), mod.get("b").getAsInt()));
                        if (mod.has("alpha")) m.alpha = mod.get("alpha").getAsInt();
                        if (mod.has("renderMode")) m.renderMode = mod.get("renderMode").getAsInt();
                        if (mod.has("notifyMode")) m.notifyMode = mod.get("notifyMode").getAsInt();

                        if (m instanceof StorageESP e) {
                            if(mod.has("chests"))e.showChests=mod.get("chests").getAsBoolean();
                            if(mod.has("enderChests"))e.showEnderChests=mod.get("enderChests").getAsBoolean();
                            if(mod.has("shulkers"))e.showShulkers=mod.get("shulkers").getAsBoolean();
                            if(mod.has("barrels"))e.showBarrels=mod.get("barrels").getAsBoolean();
                            if(mod.has("hoppers"))e.showHoppers=mod.get("hoppers").getAsBoolean();
                            if(mod.has("tracers"))e.showTracers=mod.get("tracers").getAsBoolean();
                        } else if (m instanceof PlayerESP e) {
                            if(mod.has("box"))e.showBox=mod.get("box").getAsBoolean();
                            if(mod.has("tracers"))e.showTracers=mod.get("tracers").getAsBoolean();
                        } else if (m instanceof SuspiciousESP e) {
                            if(mod.has("trader"))e.showWanderingTrader=mod.get("trader").getAsBoolean();
                            if(mod.has("llamas"))e.showLlamas=mod.get("llamas").getAsBoolean();
                            if(mod.has("tracers"))e.showTracers=mod.get("tracers").getAsBoolean();
                        } else if (m instanceof BeehiveESP e) {
                            if(mod.has("tracers"))e.showTracers=mod.get("tracers").getAsBoolean();
                        } else if (m instanceof AmethystESP e) {
                            if(mod.has("clusters"))e.showClusters=mod.get("clusters").getAsBoolean();
                            if(mod.has("budding"))e.showBuddingAmethyst=mod.get("budding").getAsBoolean();
                            if(mod.has("tracers"))e.showTracers=mod.get("tracers").getAsBoolean();
                        } else if (m instanceof BlockESP e) {
                            if(mod.has("tracers"))e.showTracers=mod.get("tracers").getAsBoolean();
                            if(mod.has("enabledBlocks")){e.clearBlocks();for(JsonElement b:mod.getAsJsonArray("enabledBlocks"))e.enableBlock(b.getAsString());}
                        } else if (m instanceof ChunkBot e) {
                            if(mod.has("tracers"))e.showTracers=mod.get("tracers").getAsBoolean();
                            if(mod.has("scanSpeed"))e.scanSpeed=mod.get("scanSpeed").getAsInt();
                        } else if (m instanceof HUD e) {
                            if(mod.has("coords"))e.showCoordinates=mod.get("coords").getAsBoolean();
                            if(mod.has("direction"))e.showDirection=mod.get("direction").getAsBoolean();
                            if(mod.has("fps"))e.showFPS=mod.get("fps").getAsBoolean();
                            if(mod.has("modules"))e.showModules=mod.get("modules").getAsBoolean();
                            if(mod.has("hudR")&&mod.has("hudG")&&mod.has("hudB"))e.hudColor=new Color(mod.get("hudR").getAsInt(),mod.get("hudG").getAsInt(),mod.get("hudB").getAsInt());
                        } else if (m instanceof Theme) {
                            if(mod.has("rainbow"))Theme.rainbow=mod.get("rainbow").getAsBoolean();
                            if(mod.has("breathing"))Theme.rainbowBreathing=mod.get("breathing").getAsBoolean();
                            if(mod.has("speed"))Theme.rainbowSpeed=mod.get("speed").getAsInt();
                            if(mod.has("preset"))Theme.applyPreset(mod.get("preset").getAsInt());
                            if(mod.has("themeMode"))Theme.themeMode=mod.get("themeMode").getAsInt();
                        } else if (m instanceof Freecam) {
                            if(mod.has("speed"))Freecam.speed=mod.get("speed").getAsFloat();
                        } else if (m instanceof AutoTotem e) {
                            if(mod.has("speed"))e.speed=mod.get("speed").getAsInt();
                        } else if (m instanceof KeyPearl e) {
                            if(mod.has("keyCode"))e.keyCode=mod.get("keyCode").getAsInt();
                            if(mod.has("delay"))e.switchBackDelay=mod.get("delay").getAsInt();
                        } else if (m instanceof CrystalOptimizer e) {
                            if(mod.has("activateKey"))e.activateKey=mod.get("activateKey").getAsInt();
                            if(mod.has("autoBreak"))e.autoBreak=mod.get("autoBreak").getAsBoolean();
                            if(mod.has("autoPlace"))e.autoPlace=mod.get("autoPlace").getAsBoolean();
                            if(mod.has("placeDelay"))e.placeDelay=mod.get("placeDelay").getAsInt();
                            if(mod.has("breakDelay"))e.breakDelay=mod.get("breakDelay").getAsInt();
                            if(mod.has("placeRange"))e.placeRange=mod.get("placeRange").getAsDouble();
                            if(mod.has("breakRange"))e.breakRange=mod.get("breakRange").getAsDouble();
                            if(mod.has("antiSuicide"))e.antiSuicide=mod.get("antiSuicide").getAsBoolean();
                            if(mod.has("minHealth"))e.minHealth=mod.get("minHealth").getAsDouble();
                        } else if (m instanceof PVPTweaks) {
                            if(mod.has("noParticles"))PVPTweaks.noParticles=mod.get("noParticles").getAsBoolean();
                            if(mod.has("noCameraShake"))PVPTweaks.noCameraShake=mod.get("noCameraShake").getAsBoolean();
                            if(mod.has("noFireOverlay"))PVPTweaks.noFireOverlay=mod.get("noFireOverlay").getAsBoolean();
                            if(mod.has("noBobbing"))PVPTweaks.noBobbing=mod.get("noBobbing").getAsBoolean();
                            if(mod.has("lowFire"))PVPTweaks.lowFire=mod.get("lowFire").getAsBoolean();
                        } else if (m instanceof Custom) {
                            if(mod.has("trailEnabled"))Custom.trailEnabled=mod.get("trailEnabled").getAsBoolean();
                            if(mod.has("trailLength"))Custom.trailLength=mod.get("trailLength").getAsInt();
                            if(mod.has("trailR"))Custom.trailR=mod.get("trailR").getAsInt();
                            if(mod.has("trailG"))Custom.trailG=mod.get("trailG").getAsInt();
                            if(mod.has("trailB"))Custom.trailB=mod.get("trailB").getAsInt();
                            if(mod.has("trailThickness"))Custom.trailThickness=mod.get("trailThickness").getAsInt();
                            if(mod.has("trailFade"))Custom.trailFade=mod.get("trailFade").getAsBoolean();
                            if(mod.has("trailRainbow"))Custom.trailRainbow=mod.get("trailRainbow").getAsBoolean();
                            if(mod.has("jumpESP"))Custom.jumpESP=mod.get("jumpESP").getAsBoolean();
                            if(mod.has("jumpR"))Custom.jumpR=mod.get("jumpR").getAsInt();
                            if(mod.has("jumpG"))Custom.jumpG=mod.get("jumpG").getAsInt();
                            if(mod.has("jumpB"))Custom.jumpB=mod.get("jumpB").getAsInt();
                            if(mod.has("jumpSize"))Custom.jumpSize=mod.get("jumpSize").getAsInt();
                            if(mod.has("roninHat"))Custom.roninHat=mod.get("roninHat").getAsBoolean();
                            if(mod.has("roninR"))Custom.roninR=mod.get("roninR").getAsInt();
                            if(mod.has("roninG"))Custom.roninG=mod.get("roninG").getAsInt();
                            if(mod.has("roninB"))Custom.roninB=mod.get("roninB").getAsInt();
                        } else if (m instanceof KrystalPlus) {
                            if(mod.has("guiR"))GuiModule.guiColorR=mod.get("guiR").getAsInt();
                            if(mod.has("guiG"))GuiModule.guiColorG=mod.get("guiG").getAsInt();
                            if(mod.has("guiB"))GuiModule.guiColorB=mod.get("guiB").getAsInt();
                        } else if (m instanceof AutoArmor e) {
                            if(mod.has("equipDelay"))e.equipDelay=mod.get("equipDelay").getAsInt();
                        } else if (m instanceof TargetHUD) {
                            if(mod.has("showArmor"))TargetHUD.showArmor=mod.get("showArmor").getAsBoolean();
                            if(mod.has("showHeldItem"))TargetHUD.showHeldItem=mod.get("showHeldItem").getAsBoolean();
                        } else if (m instanceof HandView) {
                            if(mod.has("scaleX"))HandView.scaleX=mod.get("scaleX").getAsFloat();
                            if(mod.has("scaleY"))HandView.scaleY=mod.get("scaleY").getAsFloat();
                            if(mod.has("scaleZ"))HandView.scaleZ=mod.get("scaleZ").getAsFloat();
                            if(mod.has("posX"))HandView.posX=mod.get("posX").getAsFloat();
                            if(mod.has("posY"))HandView.posY=mod.get("posY").getAsFloat();
                            if(mod.has("posZ"))HandView.posZ=mod.get("posZ").getAsFloat();
                            if(mod.has("swingSpeed"))HandView.swingSpeed=mod.get("swingSpeed").getAsFloat();
                        } else if (m instanceof SoundESP) {
                            if(mod.has("footsteps"))SoundESP.showFootsteps=mod.get("footsteps").getAsBoolean();
                            if(mod.has("explosions"))SoundESP.showExplosions=mod.get("explosions").getAsBoolean();
                            if(mod.has("chests"))SoundESP.showChests=mod.get("chests").getAsBoolean();
                        } else if (m instanceof KillEffects) {
                            if(mod.has("effectType"))KillEffects.effectType=mod.get("effectType").getAsInt();
                        } else if (m instanceof PlayerTrails) {
                            if(mod.has("trailLen"))PlayerTrails.trailLength=mod.get("trailLen").getAsInt();
                            if(mod.has("trailFade"))PlayerTrails.trailFade=mod.get("trailFade").getAsBoolean();
                            if(mod.has("ptR"))PlayerTrails.trailR=mod.get("ptR").getAsInt();
                            if(mod.has("ptG"))PlayerTrails.trailG=mod.get("ptG").getAsInt();
                            if(mod.has("ptB"))PlayerTrails.trailB=mod.get("ptB").getAsInt();
                        } else if (m instanceof Waypoints) {
                            if(mod.has("showBeam"))Waypoints.showBeam=mod.get("showBeam").getAsBoolean();
                            if(mod.has("showDist"))Waypoints.showDistance=mod.get("showDist").getAsBoolean();
                            if(mod.has("waypoints")){
                                Waypoints.waypoints.clear();
                                for(JsonElement we:mod.getAsJsonArray("waypoints")){
                                    JsonObject wo=we.getAsJsonObject();
                                    Waypoints.waypoints.add(new Waypoints.Waypoint(wo.get("name").getAsString(),
                                        wo.get("x").getAsDouble(),wo.get("y").getAsDouble(),wo.get("z").getAsDouble(),
                                        wo.get("r").getAsInt(),wo.get("g").getAsInt(),wo.get("b").getAsInt()));
                                }
                            }
                        } else if (m instanceof HitboxExpander) {
                            if(mod.has("expandSize"))HitboxExpander.expandSize=mod.get("expandSize").getAsFloat();
                            if(mod.has("showHitbox"))HitboxExpander.showHitbox=mod.get("showHitbox").getAsBoolean();
                        } else if (m instanceof FakePlayer) {
                            if(mod.has("showHitbox"))FakePlayer.showHitbox=mod.get("showHitbox").getAsBoolean();
                        } else if (m instanceof MusicPlayer) {
                            if(mod.has("currentTrack"))MusicPlayer.currentTrack=mod.get("currentTrack").getAsInt();
                            if(mod.has("bpm"))MusicPlayer.bpm=mod.get("bpm").getAsInt();
                            if(mod.has("spotifyMode"))MusicPlayer.spotifyMode=mod.get("spotifyMode").getAsBoolean();
                            if(mod.has("checkInterval"))MusicPlayer.checkInterval=mod.get("checkInterval").getAsInt();
                            if(mod.has("volume"))MusicPlayer.volume=mod.get("volume").getAsInt();
                        } else if (m instanceof RadarHUD) {
                            if(mod.has("radarSize"))RadarHUD.radarSize=mod.get("radarSize").getAsInt();
                            if(mod.has("radarRange"))RadarHUD.radarRange=mod.get("radarRange").getAsInt();
                            if(mod.has("showMobs"))RadarHUD.showMobs=mod.get("showMobs").getAsBoolean();
                        } else if (m instanceof BlockHighlight) {
                            if(mod.has("rainbow"))BlockHighlight.rainbow=mod.get("rainbow").getAsBoolean();
                            if(mod.has("hlR"))BlockHighlight.hlR=mod.get("hlR").getAsInt();
                            if(mod.has("hlG"))BlockHighlight.hlG=mod.get("hlG").getAsInt();
                            if(mod.has("hlB"))BlockHighlight.hlB=mod.get("hlB").getAsInt();
                        } else if (m instanceof LootBeam) {
                            if(mod.has("rareOnly"))LootBeam.rareOnly=mod.get("rareOnly").getAsBoolean();
                        } else if (m instanceof TNTTimer) {
                            if(mod.has("showCrystals"))TNTTimer.showCrystals=mod.get("showCrystals").getAsBoolean();
                        } else if (m instanceof NameTags) {
                            if(mod.has("ntHealth"))NameTags.showHealth=mod.get("ntHealth").getAsBoolean();
                            if(mod.has("ntArmor"))NameTags.showArmor=mod.get("ntArmor").getAsBoolean();
                            if(mod.has("ntDist"))NameTags.showDistance=mod.get("ntDist").getAsBoolean();
                            if(mod.has("ntPops"))NameTags.showPops=mod.get("ntPops").getAsBoolean();
                            if(mod.has("ntItems"))NameTags.showItems=mod.get("ntItems").getAsBoolean();
                            if(mod.has("ntScale"))NameTags.nameScale=mod.get("ntScale").getAsInt()/10f;
                        } else if (m instanceof DeathCoords) {
                            if(mod.has("dcWaypoint"))DeathCoords.autoWaypoint=mod.get("dcWaypoint").getAsBoolean();
                            if(mod.has("dcChat"))DeathCoords.chatMessage=mod.get("dcChat").getAsBoolean();
                        } else if (m instanceof AimLock) {
                            if(mod.has("smoothness"))AimLock.smoothness=mod.get("smoothness").getAsInt();
                            if(mod.has("holdMode"))AimLock.holdMode=mod.get("holdMode").getAsBoolean();
                            if(mod.has("range"))AimLock.range=mod.get("range").getAsFloat();
                            if(mod.has("targetPlayers"))AimLock.targetPlayers=mod.get("targetPlayers").getAsBoolean();
                            if(mod.has("visibleOnly"))AimLock.visibleOnly=mod.get("visibleOnly").getAsBoolean();
                        } else if (m instanceof DoubleAnchor) {
                            if(mod.has("autoMode"))DoubleAnchor.autoMode=mod.get("autoMode").getAsBoolean();
                            if(mod.has("placeRange"))DoubleAnchor.placeRange=(float)mod.get("placeRange").getAsDouble();
                            if(mod.has("delay"))DoubleAnchor.delay=mod.get("delay").getAsInt();
                        } else if (m instanceof FPSBooster) {
                            if(mod.has("reduceParticles"))FPSBooster.reduceParticles=mod.get("reduceParticles").getAsBoolean();
                            if(mod.has("disableAnimations"))FPSBooster.disableAnimations=mod.get("disableAnimations").getAsBoolean();
                            if(mod.has("limitEntities"))FPSBooster.limitEntities=mod.get("limitEntities").getAsBoolean();
                            if(mod.has("fastChunkLoading"))FPSBooster.fastChunkLoading=mod.get("fastChunkLoading").getAsBoolean();
                            if(mod.has("reduceClouds"))FPSBooster.reduceClouds=mod.get("reduceClouds").getAsBoolean();
                        }
                        break;
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Failed to load config: " + e.getMessage());
        }
    }
}
