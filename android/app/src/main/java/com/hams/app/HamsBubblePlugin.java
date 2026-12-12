package com.hams.app;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "HamsBubble")
public class HamsBubblePlugin extends Plugin {
    private SharedPreferences prefs() {
        return getContext().getSharedPreferences(BubbleService.PREFS, Context.MODE_PRIVATE);
    }

    private JSObject state() {
        JSObject o = new JSObject();
        o.put("permission", Settings.canDrawOverlays(getContext()));
        o.put("enabled", prefs().getBoolean("on", false));
        return o;
    }

    @PluginMethod
    public void status(PluginCall call) {
        call.resolve(state());
    }

    @PluginMethod
    public void requestPermission(PluginCall call) {
        try {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getContext().getPackageName()));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
            call.resolve(state());
        } catch (Exception e) {
            call.reject("cannot open settings");
        }
    }

    @PluginMethod
    public void enable(PluginCall call) {
        if (!Settings.canDrawOverlays(getContext())) { call.reject("overlay_permission"); return; }
        try {
            prefs().edit().putBoolean("on", true).apply();
            BubbleService.appVisible = true;
            Intent i = new Intent(getContext(), BubbleService.class);
            if (Build.VERSION.SDK_INT >= 26) getContext().startForegroundService(i); else getContext().startService(i);
            call.resolve(state());
        } catch (Exception e) {
            call.reject("start failed: " + e.getMessage());
        }
    }

    @PluginMethod
    public void disable(PluginCall call) {
        prefs().edit().putBoolean("on", false).apply();
        try { getContext().stopService(new Intent(getContext(), BubbleService.class)); } catch (Exception e) { }
        call.resolve(state());
    }

    @Override
    protected void handleOnPause() {
        super.handleOnPause();
        BubbleService.setAppVisible(false);
    }

    @Override
    protected void handleOnResume() {
        super.handleOnResume();
        BubbleService.setAppVisible(true);
    }
}
