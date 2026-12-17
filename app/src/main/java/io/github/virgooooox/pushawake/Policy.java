package io.github.virgooooox.pushawake;

import android.content.Intent;
import android.content.SharedPreferences;
import java.util.Set;

final class Policy {
    static final String PREFS = "fcm_policy";
    static final String DEFAULT = "com.openai.chatgpt";
    static final String WAKE = "wake_packages", NOW = "immediate_packages", MONITOR = "monitor";
    static final String STOPPED = "stopped_packages";
    static final String RECEIVE = "com.google.android.c2dm.intent.RECEIVE";
    static final String GMS = "com.google.android.gms";
    static boolean wake(SharedPreferences p, String pkg) {
        if (pkg == null) return false;
        try { return p != null && p.getStringSet(WAKE, Set.of(DEFAULT)).contains(pkg); }
        catch (Throwable t) { return false; }
    }
    static boolean immediate(SharedPreferences p, String pkg) {
        // Never bypass the queue without a valid, readable configuration.
        try { return p != null && wake(p,pkg) && p.getStringSet(NOW, Set.of(DEFAULT)).contains(pkg); }
        catch (Throwable t) { return false; }
    }
    // Only an explicit per-app choice can extend wake to stopped packages.
    static int deliveryFlags(SharedPreferences p, String action, String caller, int callerUid,
                             int binderUid, String pkg, String componentPkg, int flags) {
        if (!RECEIVE.equals(action) || !GMS.equals(caller) || callerUid <= 0 || callerUid != binderUid)
            return flags;
        if (pkg != null && componentPkg != null && !pkg.equals(componentPkg)) return flags;
        String target = componentPkg != null ? componentPkg : pkg;
        if (target == null || target.isEmpty() || !wake(p, target)) return flags;
        try {
            if (p.getStringSet(STOPPED, Set.of()).contains(target))
                return flags | Intent.FLAG_INCLUDE_STOPPED_PACKAGES;
        } catch (Throwable ignored) {}
        return flags;
    }
    static boolean monitor(SharedPreferences p) {
        try { return p != null && p.getBoolean(MONITOR,false); }
        catch (Throwable t) { return false; }
    }
}
