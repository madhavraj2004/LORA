package com.lora.disaster;

import android.app.ActivityManager;
import android.content.Context;
import android.util.Log;

public class MemoryManager {

    private static final long MIN_FREE_MB = 400; // won't load LLM if less free

    public static boolean canLoadLlm(Context ctx) {
        ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(info);
        long freeMb = info.availMem / (1024 * 1024);
        Log.d("MEM", "Available RAM: " + freeMb + " MB");
        return freeMb >= MIN_FREE_MB;
    }

    public static void requestGc() {
        System.gc();
        System.runFinalization();
    }

    // Check if system is in low-memory state
    public static boolean isUnderPressure(Context ctx) {
        ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo info = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(info);
        return info.lowMemory;
    }
}