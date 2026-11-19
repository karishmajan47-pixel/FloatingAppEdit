package com.helsingE.floatingappedit;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {
    SharedPreferences prefs;
    List<String> selectedApps = new ArrayList<>();
    TextView countText;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        
        // 👇 THIS IS THE MAGIC FIX FOR THE VPN PERMISSION 👇
        Intent vpnIntent = android.net.VpnService.prepare(this);
        if (vpnIntent != null) {
            // This will pop up the big Android system box
            startActivityForResult(vpnIntent, 999);
        }
        // 👆 ---------------------------------------------- 👆

        prefs = getSharedPreferences("FloatingApps", 0);
        selectedApps.clear();
        Set<String> savedApps = prefs.getStringSet("selected_apps", new HashSet<String>());
        selectedApps.addAll(savedApps);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#222222"));
        root.setPadding(40, 40, 40, 40);

        TextView title = new TextView(this);
        title.setText("HelsingDada Settings");
        title.setTextColor(Color.WHITE);
        title.setTextSize(22);
        root.addView(title);

                RadioGroup rg = new RadioGroup(this);
        rg.setOrientation(RadioGroup.VERTICAL); // Changed to VERTICAL to fit all options
        
        RadioButton rbEn = new RadioButton(this);
        rbEn.setText("English"); rbEn.setTextColor(Color.WHITE); rbEn.setId(1);
        
        RadioButton rbUr = new RadioButton(this);
        rbUr.setText("Urdu"); rbUr.setTextColor(Color.WHITE); rbUr.setId(2);
        
        // 👇 NEW LANGUAGES ADDED HERE 👇
        RadioButton rbZh = new RadioButton(this);
        rbZh.setText("Chinese"); rbZh.setTextColor(Color.WHITE); rbZh.setId(3);
        
        RadioButton rbRu = new RadioButton(this);
        rbRu.setText("Russian"); rbRu.setTextColor(Color.WHITE); rbRu.setId(4);
        
        RadioButton rbHi = new RadioButton(this);
        rbHi.setText("Hindi"); rbHi.setTextColor(Color.WHITE); rbHi.setId(5);
        
        rg.addView(rbEn); rg.addView(rbUr); rg.addView(rbZh); rg.addView(rbRu); rg.addView(rbHi);
        
        // Load the saved language and check the correct button
        String currentLang = prefs.getString("lang", "en");
        if (currentLang.equals("ur")) rbUr.setChecked(true);
        else if (currentLang.equals("zh-CN")) rbZh.setChecked(true);
        else if (currentLang.equals("ru")) rbRu.setChecked(true);
        else if (currentLang.equals("hi")) rbHi.setChecked(true);
        else rbEn.setChecked(true);
        
        // Save the correct Google Translate language code when clicked
        rg.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(RadioGroup group, int checkedId) {
                String langCode = "en";
                if (checkedId == 2) langCode = "ur";
                else if (checkedId == 3) langCode = "zh-CN"; // Simplified Chinese
                else if (checkedId == 4) langCode = "ru";
                else if (checkedId == 5) langCode = "hi";
                
                prefs.edit().putString("lang", langCode).apply();
            }
        });
        root.addView(rg);

        countText = new TextView(this);
        countText.setTextColor(Color.YELLOW);
        countText.setText("Selected: " + selectedApps.size() + " / 6 apps (+ VPN)");
        root.addView(countText);

        Button startBtn = new Button(this);
        startBtn.setText("START FLOATING APP");
        startBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(MainActivity.this)) {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                    Toast.makeText(MainActivity.this, "Allow 'Display over other apps' then try again.", Toast.LENGTH_LONG).show();
                } else {
                    startService(new Intent(MainActivity.this, FloatingService.class));
                    Toast.makeText(MainActivity.this, "Floating App Started!", Toast.LENGTH_SHORT).show();
                }
            }
        });
        root.addView(startBtn);

        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        
        PackageManager pm = getPackageManager();
        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> apps = pm.queryIntentActivities(mainIntent, 0);

        for (ResolveInfo ri : apps) {
            final String pkg = ri.activityInfo.packageName;
            
            CheckBox cb = new CheckBox(this);
            cb.setText(ri.loadLabel(pm).toString());
            cb.setTextColor(Color.WHITE);
            cb.setChecked(selectedApps.contains(pkg));
            cb.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    CheckBox c = (CheckBox) v;
                    if (c.isChecked()) {
                        if (selectedApps.size() >= 7) {
                            c.setChecked(false);
                            Toast.makeText(MainActivity.this, "Max 7 apps allowed", Toast.LENGTH_SHORT).show();
                        } else {
                            selectedApps.add(pkg);
                        }
                    } else {
                        selectedApps.remove(pkg);
                    }
                    prefs.edit().putStringSet("selected_apps", new HashSet<>(selectedApps)).apply();
                   countText.setText("Selected: " + selectedApps.size() + " / 6 apps (+ VPN)");
                }
            });
            list.addView(cb);
        }

        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f));

        setContentView(root);
    }
}
