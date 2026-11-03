package com.helsingE.floatingappedit;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;

import java.util.List;

public class ScreenTranslatorService extends AccessibilityService {

    public static String capturedText = "";

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Not used for real-time, we will pull text on demand
    }

    @Override
    public void onInterrupt() {
    }

    // This method is called by our FloatingService when double-tapped
    public static void grabText(AccessibilityService service) {
        AccessibilityNodeInfo root = service.getRootInActiveWindow();
        if (root == null) {
            Toast.makeText(service, "Could not read screen", Toast.LENGTH_SHORT).show();
            return;
        }

        StringBuilder sb = new StringBuilder();
        extractText(root, sb);
        
        if (sb.length() > 0) {
            capturedText = sb.toString();
            // Copy to clipboard for the user
            android.content.ClipboardManager clipboard = (android.content.ClipboardManager) service.getSystemService(CLIPBOARD_SERVICE);
            android.content.ClipData clip = android.content.ClipData.newPlainText("Translated Text", capturedText);
            clipboard.setPrimaryClip(clip);
            Toast.makeText(service, "Screen Text Copied! Opening Translator...", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(service, "No text found on screen", Toast.LENGTH_SHORT).show();
        }
    }

    private static void extractText(AccessibilityNodeInfo node, StringBuilder sb) {
        if (node == null) return;
        if (node.getText() != null) {
            sb.append(node.getText().toString()).append(" ");
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            extractText(node.getChild(i), sb);
        }
    }
}
