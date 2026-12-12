package com.hams.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;

/** خدمة الفقاعة العائمة: تظهر فوق التطبيقات الأخرى حين يكون همس في الخلفية. */
public class BubbleService extends Service {
    static final String PREFS = "hams_bubble";
    static final String CH = "hams_bubble";
    static BubbleService instance = null;
    static volatile boolean appVisible = false;
    static volatile int pending = 0;          // همسات جديدة لم تُقرأ
    static Context appCtx = null;
    static final int[] MSG_IDS = {4218, 4219, 4220};

    private WindowManager wm;
    private BubbleView view;
    private WindowManager.LayoutParams lp;
    private int size;
    private final Handler h = new Handler(Looper.getMainLooper());
    private boolean attached = false;

    @Override
    public IBinder onBind(Intent i) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        size = (int) (68 * getResources().getDisplayMetrics().density);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startAsForeground();
        refresh();
        return START_STICKY;
    }

    private void startAsForeground() {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26 && nm != null) {
            NotificationChannel c = new NotificationChannel(CH, "Hams bubble", NotificationManager.IMPORTANCE_MIN);
            c.setShowBadge(false);
            nm.createNotificationChannel(c);
        }
        Intent open = new Intent(this, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new NotificationCompat.Builder(this, CH)
                .setContentTitle("همس")
                .setContentText("الفقاعة العائمة مفعّلة")
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentIntent(pi)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .build();
        int type = Build.VERSION.SDK_INT >= 34 ? ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE : 0;
        ServiceCompat.startForeground(this, 4217, n, type);
    }

    /** يُستدعى من المكوّن الإضافي عند تغيّر ظهور التطبيق. */
    static void setAppVisible(boolean v) {
        appVisible = v;
        if (v) {
            pending = 0;
            try {
                if (appCtx != null) {
                    NotificationManager nm = (NotificationManager) appCtx.getSystemService(Context.NOTIFICATION_SERVICE);
                    if (nm != null) for (int id : MSG_IDS) nm.cancel(id);
                }
            } catch (Exception e) { }
        }
        final BubbleService s = instance;
        if (s != null) s.h.post(new Runnable() { public void run() { s.refresh(); } });
    }

    /** وصل همس جديد والتطبيق خارج الواجهة: أظهر الفقاعة بعدّاد ونبضة. */
    static void incoming(Context c) {
        try {
            appCtx = c.getApplicationContext();
            SharedPreferences sp = appCtx.getSharedPreferences(PREFS, MODE_PRIVATE);
            if (appVisible || !sp.getBoolean("on", false) || !Settings.canDrawOverlays(appCtx)) return;
            pending++;
            final BubbleService s = instance;
            if (s != null) {
                s.h.post(new Runnable() { public void run() { s.refresh(); } });
            } else {
                Intent i = new Intent(appCtx, BubbleService.class);
                if (Build.VERSION.SDK_INT >= 26) appCtx.startForegroundService(i); else appCtx.startService(i);
            }
        } catch (Exception e) { }
    }

    void refresh() {
        if (appVisible || pending <= 0 || !Settings.canDrawOverlays(this)) { detach(); return; }
        attach();
        if (attached && view != null) { view.setCount(pending); view.pulse(); }
    }

    private void attach() {
        if (attached) return;
        try {
            view = new BubbleView(this);
            int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    : WindowManager.LayoutParams.TYPE_PHONE;
            lp = new WindowManager.LayoutParams(size, size, type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.START;
            DisplayMetrics dm = getResources().getDisplayMetrics();
            SharedPreferences sp = getSharedPreferences(PREFS, MODE_PRIVATE);
            lp.x = sp.getInt("x", dm.widthPixels - size);
            lp.y = sp.getInt("y", dm.heightPixels / 3);
            view.setOnTouchListener(new Touch());
            wm.addView(view, lp);
            attached = true;
        } catch (Exception e) {
            attached = false;
        }
    }

    private void detach() {
        if (!attached) return;
        try { wm.removeView(view); } catch (Exception e) { }
        attached = false;
    }

    private void openApp() {
        pending = 0;
        detach();
        Intent open = new Intent(this, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(open);
    }

    private void vib(long ms) {
        try {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (v == null) return;
            if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
            else v.vibrate(ms);
        } catch (Exception e) { }
    }

    private void hideForever() {
        vib(60);
        pending = 0;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("on", false).apply();
        detach();
        stopForeground(true);
        stopSelf();
    }

    private class Touch implements View.OnTouchListener {
        float downX, downY; int startX, startY; boolean moved; long t0;
        final Runnable longPress = new Runnable() { public void run() { if (!moved) hideForever(); } };

        @Override
        public boolean onTouch(View v, MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = e.getRawX(); downY = e.getRawY(); startX = lp.x; startY = lp.y; moved = false; t0 = System.currentTimeMillis();
                    h.postDelayed(longPress, 800);
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                    if (!moved && (Math.abs(dx) > 14 || Math.abs(dy) > 14)) { moved = true; h.removeCallbacks(longPress); }
                    if (moved) {
                        lp.x = (int) (startX + dx); lp.y = (int) (startY + dy);
                        try { wm.updateViewLayout(view, lp); } catch (Exception ex) { }
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                    h.removeCallbacks(longPress);
                    if (!moved) {
                        if (System.currentTimeMillis() - t0 < 700) openApp();
                    } else {
                        snap();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    h.removeCallbacks(longPress);
                    return true;
            }
            return false;
        }
    }

    private void snap() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int target = (lp.x + size / 2 < dm.widthPixels / 2) ? 0 : dm.widthPixels - size;
        int maxY = dm.heightPixels - size;
        if (lp.y < 0) lp.y = 0;
        if (lp.y > maxY) lp.y = maxY;
        lp.x = target;
        try { wm.updateViewLayout(view, lp); } catch (Exception ex) { }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putInt("x", lp.x).putInt("y", lp.y).apply();
    }

    @Override
    public void onDestroy() {
        detach();
        instance = null;
        super.onDestroy();
    }
}
