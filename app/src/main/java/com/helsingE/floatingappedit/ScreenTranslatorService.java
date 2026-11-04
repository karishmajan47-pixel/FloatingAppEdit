package com.helsingE.floatingappedit;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

public class ScreenTranslatorService extends AccessibilityService {

    private BroadcastReceiver grabTextReceiver;

    @Override
    public void onServiceConnected() {
        super.onServiceConnected();
        
        grabTextReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String extractedText = getScreenText();
                Intent reply = new Intent("SCREEN_TEXT_RESULT");
                reply.putExtra("text", extractedText);
                sendBroadcast(reply);
            }
        };

        IntentFilter filter = new IntentFilter("GRAB_SCREEN_TEXT");
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(grabTextReceiver, filter, 2); // 2 = RECEIVER_EXPORTED
        } else {
            registerReceiver(grabTextReceiver, filter);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (grabTextReceiver != null) {
            unregisterReceiver(grabTextReceiver);
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {}

    private String getScreenText() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return "";
        
        StringBuilder sb = new StringBuilder();
        extractText(root, sb);
        return sb.toString();
    }

    private void extractText(AccessibilityNodeInfo node, StringBuilder sb) {
        if (node == null) return;
        
        if (node.getText() != null) {
            sb.append(node.getText().toString()).append("\n");
        }
        
        for (int i = 0; i < node.getChildCount(); i++) {
            extractText(node.getChild(i), sb);
        }
    }
}
