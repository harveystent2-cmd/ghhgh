package com.krystal.modules.client;

import com.krystal.client.KrystalClient;
import com.krystal.modules.Module;
import net.minecraft.client.MinecraftClient;
import java.awt.Color;
import java.io.BufferedReader;
import java.io.InputStreamReader;

public class MusicPlayer extends Module {
    public static boolean isPlaying = false;
    public static String currentSong = "";
    public static String currentArtist = "";
    public static long lastCheck = 0;
    public static int checkInterval = 3;
    public static int volume = 50; // 0-100

    // Fallback noteblock mode
    public static int currentTrack = 0;
    public static final String[] TRACK_NAMES = {"Calm Piano", "8-Bit March", "Ambient Pulse"};
    public static int bpm = 120;
    public static boolean spotifyMode = true;

    private int beatIndex = 0;
    private long lastBeat = 0;
    private static final float[][] TRACKS = {
        {1.0f, 0.8f, 0.9f, 1.0f, 0.75f, 0.9f, 1.0f, 0.85f, 0.7f, 1.1f, 0.9f, 0.8f, 1.0f, 0.75f, 0.85f, 0.95f},
        {0.5f, 0.5f, 1.0f, 0.5f, 0.7f, 0.5f, 1.2f, 0.5f, 0.5f, 0.5f, 1.0f, 0.5f, 0.8f, 1.0f, 1.2f, 1.5f},
        {0.6f, 0.7f, 0.6f, 0.8f, 0.6f, 0.7f, 0.6f, 0.9f, 0.6f, 0.7f, 0.6f, 1.0f, 0.6f, 0.7f, 0.6f, 0.8f}
    };

    public MusicPlayer() {
        super("SpotiPlay", "Spotify display & controls", Category.CLIENT);
        this.color = new Color(30, 215, 96);
    }

    @Override public boolean hasSettings() { return true; }
    @Override protected void onEnable() { isPlaying = true; beatIndex = 0; lastBeat = 0; lastCheck = 0; }
    @Override protected void onDisable() { isPlaying = false; currentSong = ""; currentArtist = ""; }

    @Override
    public void onTick() {
        if (!isEnabled()) return;
        MinecraftClient mc = KrystalClient.MC;
        if (mc.player == null) return;

        if (spotifyMode) {
            long now = System.currentTimeMillis();
            if (now - lastCheck > checkInterval * 1000L) {
                lastCheck = now;
                pollSpotify();
            }
        } else {
            long now = System.currentTimeMillis();
            long interval = 60000L / bpm;
            if (now - lastBeat < interval) return;
            lastBeat = now;
            float[] track = TRACKS[currentTrack % TRACKS.length];
            float pitch = track[beatIndex % track.length];
            beatIndex++;
            mc.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(
                net.minecraft.sound.SoundEvents.BLOCK_NOTE_BLOCK_HARP.value(), pitch, volume / 100f));
        }
    }

    private void pollSpotify() {
        try {
            String os = System.getProperty("os.name", "").toLowerCase();
            ProcessBuilder pb;
            if (os.contains("win")) {
                pb = new ProcessBuilder("powershell", "-Command",
                    "(Get-Process -Name Spotify -ErrorAction SilentlyContinue | Where-Object {$_.MainWindowTitle -ne ''}).MainWindowTitle");
            } else if (os.contains("mac")) {
                pb = new ProcessBuilder("osascript", "-e",
                    "tell application \"System Events\" to if exists (process \"Spotify\") then tell process \"Spotify\" to return name of window 1");
            } else {
                pb = new ProcessBuilder("bash", "-c",
                    "xdotool search --name 'Spotify' getactivewindow getwindowname 2>/dev/null || wmctrl -l | grep -i spotify | sed 's/.*Spotify//' | head -1");
            }
            pb.redirectErrorStream(true);
            Process proc = pb.start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(proc.getInputStream()));
            String line = reader.readLine();
            proc.waitFor();
            if (line != null && !line.trim().isEmpty()) {
                String title = line.trim();
                if (title.contains(" - ") && !title.equalsIgnoreCase("Spotify") && !title.equalsIgnoreCase("Spotify Premium")) {
                    int dash = title.indexOf(" - ");
                    currentArtist = title.substring(0, dash).trim();
                    currentSong = title.substring(dash + 3).trim();
                } else { currentSong = ""; currentArtist = ""; }
            } else { currentSong = ""; currentArtist = ""; }
        } catch (Exception e) { currentSong = ""; currentArtist = ""; }
    }

    // Media control commands
    public static void playPause() {
        try {
            String os = System.getProperty("os.name", "").toLowerCase();
            if (os.contains("win")) {
                new ProcessBuilder("powershell", "-Command",
                    "[System.Windows.Forms.SendKeys]::SendWait('{MEDIA_PLAY_PAUSE}')").start();
            } else if (os.contains("mac")) {
                new ProcessBuilder("osascript", "-e", "tell application \"Spotify\" to playpause").start();
            }
        } catch (Exception ignored) {}
    }

    public static void nextTrack() {
        try {
            String os = System.getProperty("os.name", "").toLowerCase();
            if (os.contains("win")) {
                new ProcessBuilder("powershell", "-Command",
                    "[System.Windows.Forms.SendKeys]::SendWait('{MEDIA_NEXT_TRACK}')").start();
            } else if (os.contains("mac")) {
                new ProcessBuilder("osascript", "-e", "tell application \"Spotify\" to next track").start();
            }
        } catch (Exception ignored) {}
    }

    public static void prevTrack() {
        try {
            String os = System.getProperty("os.name", "").toLowerCase();
            if (os.contains("win")) {
                new ProcessBuilder("powershell", "-Command",
                    "[System.Windows.Forms.SendKeys]::SendWait('{MEDIA_PREV_TRACK}')").start();
            } else if (os.contains("mac")) {
                new ProcessBuilder("osascript", "-e", "tell application \"Spotify\" to previous track").start();
            }
        } catch (Exception ignored) {}
    }

    public static boolean hasSpotifySong() { return spotifyMode && !currentSong.isEmpty(); }
    public static String getDisplayText() {
        if (spotifyMode && !currentSong.isEmpty()) return currentArtist + " - " + currentSong;
        if (!spotifyMode) return TRACK_NAMES[currentTrack % TRACK_NAMES.length];
        return "No song playing";
    }
}
