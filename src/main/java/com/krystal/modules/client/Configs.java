package com.krystal.modules.client;

import com.krystal.config.ConfigManager;
import com.krystal.modules.Module;
import net.fabricmc.loader.api.FabricLoader;
import java.awt.Color;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public class Configs extends Module {
    private static final Path CONFIGS_DIR = FabricLoader.getInstance().getConfigDir().resolve("krystal").resolve("configs");
    
    // State for the GUI panel
    public String newConfigName = "";
    public boolean typing = false;
    public List<String> savedConfigs = new ArrayList<>();
    
    // Load animation
    public String lastLoadedConfig = "";
    public long loadAnimTime = 0;
    
    public Configs() {
        super("Configs", "Save & load client presets", Category.CLIENT);
        this.color = new Color(100, 200, 255);
        refreshConfigList();
    }
    
    @Override public boolean hasSettings() { return true; }
    
    public void refreshConfigList() {
        savedConfigs.clear();
        try {
            Files.createDirectories(CONFIGS_DIR);
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(CONFIGS_DIR, "*.json")) {
                for (Path p : stream) {
                    String name = p.getFileName().toString();
                    savedConfigs.add(name.replace(".json", ""));
                }
            }
            Collections.sort(savedConfigs);
        } catch (IOException e) {
            System.err.println("Failed to list configs: " + e.getMessage());
        }
    }
    
    public boolean saveConfig(String name) {
        if (name == null || name.trim().isEmpty()) return false;
        name = name.trim().replaceAll("[^a-zA-Z0-9_-]", "");
        if (name.isEmpty()) return false;
        try {
            Files.createDirectories(CONFIGS_DIR);
            Path target = CONFIGS_DIR.resolve(name + ".json");
            // Use the main config save, then copy
            ConfigManager.save();
            Path mainConfig = FabricLoader.getInstance().getConfigDir().resolve("krystal").resolve("config.json");
            if (Files.exists(mainConfig)) {
                Files.copy(mainConfig, target, StandardCopyOption.REPLACE_EXISTING);
            }
            refreshConfigList();
            return true;
        } catch (IOException e) {
            System.err.println("Failed to save config: " + e.getMessage());
            return false;
        }
    }
    
    public boolean loadConfig(String name) {
        try {
            Path source = CONFIGS_DIR.resolve(name + ".json");
            if (!Files.exists(source)) return false;
            
            // Disable ALL modules first (except GUI-related ones)
            com.krystal.client.KrystalClient client = com.krystal.client.KrystalClient.INSTANCE;
            if (client != null) {
                for (Module m : client.getModuleManager().getModules()) {
                    if (m.isEnabled() && !(m instanceof GuiModule) && !(m instanceof Configs)) {
                        m.setEnabled(false);
                    }
                }
            }
            
            Path mainConfig = FabricLoader.getInstance().getConfigDir().resolve("krystal").resolve("config.json");
            Files.copy(source, mainConfig, StandardCopyOption.REPLACE_EXISTING);
            ConfigManager.load();
            lastLoadedConfig = name;
            loadAnimTime = System.currentTimeMillis();
            return true;
        } catch (IOException e) {
            System.err.println("Failed to load config: " + e.getMessage());
            return false;
        }
    }
    
    public boolean deleteConfig(String name) {
        try {
            Path target = CONFIGS_DIR.resolve(name + ".json");
            Files.deleteIfExists(target);
            refreshConfigList();
            return true;
        } catch (IOException e) {
            return false;
        }
    }
    
    public boolean hasLoadAnimation() {
        return System.currentTimeMillis() - loadAnimTime < 1500;
    }
    
    public float getLoadAnimProgress() {
        float elapsed = (System.currentTimeMillis() - loadAnimTime) / 1500f;
        return Math.min(1f, elapsed);
    }
}
