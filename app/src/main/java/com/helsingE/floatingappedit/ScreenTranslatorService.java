package com.helsingE.floatingappedit;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.List;

public class ScreenTranslatorService extends AccessibilityService {

    @Override
    public void onServiceConnected() {
        super.onServiceConnected();
        
        // Listen for the signal from FloatingService to grab text
        IntentFilter filter = new IntentFilter("GRAB_SCREEN_TEXT");
        registerReceiver(new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String extractedText = getScreenText();
                Intent reply = new Intent("SCREEN_TEXT_RESULT");
                reply.putExtra("text", extractedText);
                sendBroadcast(reply);
            }
        }, filter, Context.RECEIVER_EXPORTED);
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
