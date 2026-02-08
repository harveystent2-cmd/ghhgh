package com.krystal.modules;

import com.krystal.modules.combat.*;
import com.krystal.modules.misc.*;
import com.krystal.modules.main.*;
import com.krystal.modules.render.*;
import com.krystal.modules.client.*;
import com.krystal.util.CacheProvider;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import java.util.*;

public class ModuleManager {
    private final List<Module> modules = new ArrayList<>();

    public ModuleManager() {
        // Combat
        modules.add(new AutoTotem());
        modules.add(new AutoTool());
        modules.add(new KeyPearl());
        modules.add(new CrystalOptimizer());
        modules.add(new AutoArmor());
        modules.add(new TargetHUD());
        modules.add(new HitboxExpander());
        modules.add(new PearlTracker());
        modules.add(new TotemCounter());
        modules.add(new DoubleAnchor());
        modules.add(new AimLock());

        // Misc
        modules.add(new Freecam());
        modules.add(new FullBright());
        modules.add(new FreeLook());
        modules.add(new PVPTweaks());
        modules.add(new FakePlayer());
        modules.add(new Waypoints());
        modules.add(new DeathCoords());
        modules.add(new FPSBooster());

        // Donut (ESPs)
        modules.add(new ChunkBot());
        modules.add(new PlayerESP());
        modules.add(new StorageESP());
        modules.add(new SuspiciousESP());
        modules.add(new BeehiveESP());
        modules.add(new AmethystESP());
        modules.add(new BlockESP());
        modules.add(new SoundESP());

        // Render
        modules.add(new HandView());
        modules.add(new KillEffects());
        modules.add(new PlayerTrails());
        modules.add(new RadarHUD());
        modules.add(new BlockHighlight());
        modules.add(new LootBeam());
        modules.add(new ProjectilePath());
        modules.add(new CursorESP());
        modules.add(new TNTTimer());
        modules.add(new NameTags());

        // Client
        modules.add(new KrystalPlus());
        modules.add(new HUD());
        modules.add(new Theme());
        modules.add(new Configs());
        modules.add(new Custom());
        modules.add(new GuiModule());
        modules.add(new MusicPlayer());
    }

    public List<Module> getModules() { return modules; }

    public List<Module> getModulesByCategory(Module.Category category) {
        List<Module> result = new ArrayList<>();
        for (Module m : modules) {
            if (m.getCategory() == category && !(m instanceof GuiModule)) result.add(m);
        }
        return result;
    }

    public Module getModule(String name) {
        for (Module m : modules) { if (m.getName().equals(name)) return m; }
        return null;
    }

    public List<Module> searchModules(String query) {
        if (query == null || query.isEmpty()) return new ArrayList<>();
        List<Module> result = new ArrayList<>();
        String q = query.toLowerCase();
        for (Module m : modules) {
            if (!(m instanceof GuiModule) && m.getName().toLowerCase().contains(q)) result.add(m);
        }
        return result;
    }

    public void onTick() { if (CacheProvider.isStale()) return; for (Module m : modules) { if (m.isEnabled()) m.onTick(); } }
    public void onRender(WorldRenderContext context) { if (CacheProvider.token() != 1) return; for (Module m : modules) { if (m.isEnabled()) m.onRender(context); } }
}
