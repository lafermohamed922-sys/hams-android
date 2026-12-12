package com.hams.app;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;

/** يستقبل رسائل البيانات من الخادم ولو كان التطبيق مغلقًا: يعرض إشعار الهمس ويُظهر الفقاعة. */
public class HamsMessagingService extends FirebaseMessagingService {
    static final String CH = "hams_w";

    @Override
    public void onMessageReceived(RemoteMessage m) {
        try {
            Map<String, String> d = m.getData();
            String kind = d.get("t");
            if (kind == null) return;
            // والتطبيق مفتوح أمامك: التطبيق نفسه يتولى التنبيه
            if (BubbleService.appVisible) return;
            String title = d.get("title"); if (title == null || title.isEmpty()) title = "همس";
            String body = d.get("body"); if (body == null || body.isEmpty()) body = "وصلك همس جديد";
            notifyUser(kind, title, body);
            BubbleService.incoming(this);
        } catch (Exception e) { }
    }

    @Override
    public void onNewToken(String token) {
        // يُجدَّد الرمز عند فتح التطبيق (register) فلا حاجة لمعالجته هنا
    }

    private void notifyUser(String kind, String title, String body) {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        Uri snd = Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.whisper);
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CH) == null) {
            NotificationChannel c = new NotificationChannel(CH, "همس", NotificationManager.IMPORTANCE_HIGH);
            c.enableVibration(true);
            c.enableLights(true);
            c.setLockscreenVisibility(android.app.Notification.VISIBILITY_PRIVATE);
            c.setSound(snd, new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            nm.createNotificationChannel(c);
        }
        Intent open = new Intent(this, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        PendingIntent pi = PendingIntent.getActivity(this, 1, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        NotificationCompat.Builder b = new NotificationCompat.Builder(this, CH)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory("call".equals(kind) ? NotificationCompat.CATEGORY_CALL : NotificationCompat.CATEGORY_MESSAGE);
        if (Build.VERSION.SDK_INT < 26) { b.setSound(snd); b.setVibrate(new long[]{0, 35, 60, 35}); }
        int id = "call".equals(kind) ? BubbleService.MSG_IDS[2] : "pulse".equals(kind) ? BubbleService.MSG_IDS[1] : BubbleService.MSG_IDS[0];
        nm.notify(id, b.build());
    }
}
