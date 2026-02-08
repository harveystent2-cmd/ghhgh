package com.krystal.gui;

import com.krystal.client.KrystalClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import java.util.*;

public class NotificationManager {
    private static List<Notification> notifications = new ArrayList<>();
    
    public static void notify(String message, int mode) {
        MinecraftClient mc = KrystalClient.MC;
        if (mc == null) return;
        
        if (mode == 1 && mc.player != null) {
            // Chat
            mc.player.sendMessage(Text.literal("§b[Krystal] §f" + message), false);
        } else if (mode == 2 || mode == 3) {
            // Screen notification
            notifications.add(new Notification(message, System.currentTimeMillis(), mode == 3));
        }
    }
    
    public static List<Notification> getNotifications() {
        long now = System.currentTimeMillis();
        notifications.removeIf(n -> now - n.time > 5000);
        return notifications;
    }
    
    public static class Notification {
        public String message;
        public long time;
        public boolean bottom;
        
        public Notification(String msg, long t, boolean b) {
            message = msg; time = t; bottom = b;
        }
    }
}
