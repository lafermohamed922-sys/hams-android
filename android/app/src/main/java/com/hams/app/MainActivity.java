package com.hams.app;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(HamsBubblePlugin.class);
        super.onCreate(savedInstanceState);
        BubbleService.appCtx = getApplicationContext();
        try {   // السماح بتشغيل الصوت تلقائيًا (فرقعة الفقاعة وصوت الهمس) داخل نافذة الويب
            getBridge().getWebView().getSettings().setMediaPlaybackRequiresUserGesture(false);
        } catch (Exception e) { }
    }

    @Override
    public void onResume() {
        super.onResume();
        BubbleService.setAppVisible(true);
    }

    @Override
    public void onPause() {
        super.onPause();
        BubbleService.setAppVisible(false);
    }
}
