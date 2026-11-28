package com.helsingE.floatingappedit;

import android.app.ActivityOptions;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.GridLayout;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;

public class FloatingService extends Service {
    
    private WindowManager wm;
    private SharedPreferences prefs;
    private Handler handler = new Handler(Looper.getMainLooper());
    
    BoardView boardView;
    WindowManager.LayoutParams boardParams;
    View timeColumn;
    WindowManager.LayoutParams timeParams;

    ScrollView translationOverlay;
    WindowManager.LayoutParams translationParams;
    TextView translationText;
    View calculatorOverlay;
    WindowManager.LayoutParams calcParams;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        startForegroundWithNotification();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        prefs = getSharedPreferences("FloatingApps", 0);
        
        setupBoard();
        setupTimeColumn();
        handler.postDelayed(tick, 500);

        IntentFilter filter = new IntentFilter("SCREEN_TEXT_RESULT");
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(textReceiver, filter, 2); 
        } else {
            registerReceiver(textReceiver, filter);
        }
    }

    @Override public int onStartCommand(Intent i, int f, int s) { return START_STICKY; }

    @Override public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        if (boardView != null) try { wm.removeView(boardView); } catch (Exception ignored) {}
        if (timeColumn != null) try { wm.removeView(timeColumn); } catch (Exception ignored) {}
        if (translationOverlay != null) try { wm.removeView(translationOverlay); } catch (Exception ignored) {}
        try { unregisterReceiver(textReceiver); } catch (Exception ignored) {}
    }

    int dp(int d) { return (int)(d * getResources().getDisplayMetrics().density); }

    void startForegroundWithNotification() {
        String chId = "floatpilot";
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(chId, "Floating App", NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(ch);
        }
        Notification.Builder b = (Build.VERSION.SDK_INT >= 26) ? new Notification.Builder(this, chId) : new Notification.Builder(this);
        b.setContentTitle("HelsingDada").setContentText("Running 24/7").setSmallIcon(android.R.drawable.ic_menu_compass).setOngoing(true);
        startForeground(1, b.build());
    }

    void setupBoard() {
        boardView = new BoardView(this);
        // START WITH SMALL SIZE (56dp) SO IT DOES NOT BLOCK ANYTHING WHEN CLOSED
        int size = dp(56); 
        boardParams = new WindowManager.LayoutParams(
                size, size,
                Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | 
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | 
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        boardParams.gravity = Gravity.TOP | Gravity.START;
        boardParams.x = dp(10);
        boardParams.y = dp(200);
        boardView.reloadIcons();
        
        try {
            wm.addView(boardView, boardParams);
        } catch (Exception e) {
            Toast.makeText(this, "Error: Please allow overlay permission!", Toast.LENGTH_LONG).show();
        }
    }

    class BoardView extends View {
        Paint ballPaint, ringPaint, textPaint;
        Drawable centerIcon;
        List<Drawable> icons = new ArrayList<>();
        List<String> packages = new ArrayList<>();
        float rotation = 0f;
        float ballR, orbitR, iconR;
        int mode = 0; 
        float downRawX, downRawY, lastAngle;
        int startParamX, startParamY;
        long downTime;
        boolean moved;
        long lastTapTime = 0;
        boolean appsVisible = false; 
         // ADD THIS NEW RUNNABLE HERE
        Runnable singleTapRunnable = new Runnable() {
            @Override
            public void run() {
                toggleApps(!appsVisible);
            }
        };
        BoardView(Context c) {
            super(c);
            ballPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            ringPaint.setStyle(Paint.Style.STROKE);
            ringPaint.setStrokeWidth(5);
            ringPaint.setColor(Color.parseColor("#44FFFFFF"));
            textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            textPaint.setColor(Color.WHITE);
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTypeface(Typeface.DEFAULT_BOLD);
            
            ballR = dp(22);
            orbitR = dp(65);
            iconR = dp(18);
            centerIcon = c.getResources().getDrawable(c.getResources().getIdentifier("float_icon", "drawable", c.getPackageName()));
        }

        void reloadIcons() {
            icons.clear(); packages.clear();
            PackageManager pm = getPackageManager();
            Set<String> sel = prefs.getStringSet("selected_apps", new java.util.HashSet<String>());
            List<String> pkgList = new ArrayList<>(sel);
            
            // Load your 5 selected apps
            for (int i = 0; i < 6; i++) {
                if (i < pkgList.size()) {
                    String pkg = pkgList.get(i);
                    try { icons.add(pm.getApplicationIcon(pkg)); packages.add(pkg); }
                    catch (Exception e) { icons.add(null); packages.add(null); }
                } else { icons.add(null); packages.add(null); }
            }
            
            // ADD THE CUSTOM CALCULATOR AS THE 6TH ICON
            icons.add(getResources().getDrawable(android.R.drawable.ic_menu_edit)); // Use any icon you want
            packages.add("__CALCULATOR__");
            
            invalidate();
        }

        void toggleApps(boolean show) {
            if (appsVisible == show) return;
            appsVisible = show;

            int smallSize = dp(56);
            int largeSize = dp(180);
            int oldSize = boardParams.width;
            int newSize = appsVisible ? largeSize : smallSize;

            boardParams.x -= (newSize - oldSize) / 2;
            boardParams.y -= (newSize - oldSize) / 2;

            boardParams.width = newSize;
            boardParams.height = newSize;

            wm.updateViewLayout(this, boardParams);
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            
            // DRAW YOUR CUSTOM IMAGE INSTEAD OF THE RAINBOW BALL
            if (centerIcon != null) {
                centerIcon.setBounds((int)(cx - ballR), (int)(cy - ballR), (int)(cx + ballR), (int)(cy + ballR));
                centerIcon.draw(canvas);
            } else {
                // FALLBACK: If the image fails to load, draw the rainbow ball
                float hue = (System.currentTimeMillis() / 15f) % 360f;
                int c1 = Color.HSVToColor(new float[]{hue, 1f, 1f});
                int c2 = Color.HSVToColor(new float[]{(hue + 120) % 360, 1f, 1f});
                int c3 = Color.HSVToColor(new float[]{(hue + 240) % 360, 1f, 1f});
                RadialGradient rg = new RadialGradient(cx, cy, ballR, new int[]{c1, c2, c3}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
                ballPaint.setShader(rg);
                canvas.drawCircle(cx, cy, ballR, ballPaint);
                ballPaint.setShader(null);
            }

            if (appsVisible) {
                canvas.drawCircle(cx, cy, orbitR, ringPaint);
                for (int i = 0; i < 7; i++) {
                    float angle = (float)(2 * Math.PI / 7 * i) + rotation;
                    float x = cx + orbitR * (float)Math.cos(angle);
                    float y = cy + orbitR * (float)Math.sin(angle);

                    Drawable d = icons.get(i);
                    if (d != null) {
                        d.setBounds((int)(x - iconR), (int)(y - iconR), (int)(x + iconR), (int)(y + iconR));
                        d.draw(canvas);
                    } else {
                        Paint ep = new Paint(Paint.ANTI_ALIAS_FLAG);
                        ep.setColor(Color.parseColor("#555555"));
                        canvas.drawCircle(x, y, iconR, ep);
                    }
                }
            }
            postInvalidateDelayed(50); 
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float dx = e.getX() - cx, dy = e.getY() - cy;
            float dist = (float)Math.hypot(dx, dy);

            // Touch pass-through: block nothing outside the circle
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                float touchableRadius = appsVisible ? (orbitR + iconR + dp(5)) : (ballR + dp(3));
                if (dist > touchableRadius) {
                    return false; 
                }
            }

            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    startParamX = boardParams.x; startParamY = boardParams.y;
                    downRawX = e.getRawX(); downRawY = e.getRawY();
                    downTime = System.currentTimeMillis(); moved = false;
                    
                    if (dist < ballR + dp(5)) {
                        mode = 1; 
                    } else {
                        mode = 2; 
                        lastAngle = (float)Math.atan2(dy, dx);
                    }
                    return true;
                    
                case MotionEvent.ACTION_MOVE:
                    if (Math.abs(e.getRawX() - downRawX) > 10 || Math.abs(e.getRawY() - downRawY) > 10) moved = true;
                    
                    if (mode == 1) {
                        boardParams.x = startParamX + (int)(e.getRawX() - downRawX);
                        boardParams.y = startParamY + (int)(e.getRawY() - downRawY);
                        wm.updateViewLayout(this, boardParams);
                    } else if (mode == 2) {
                        float a = (float)Math.atan2(e.getY() - cy, e.getX() - cx);
                        float delta = a - lastAngle;
                        if (delta > Math.PI) delta -= 2 * Math.PI;
                        if (delta < -Math.PI) delta += 2 * Math.PI;
                        rotation += delta; 
                        lastAngle = a; 
                        invalidate(); 
                    }
                    return true;
                    
                case MotionEvent.ACTION_UP:
                    long dt = System.currentTimeMillis() - downTime;
                    if (!moved && dt < 350) {
                        if (mode == 1) {
                            long currentTime = System.currentTimeMillis();
                            if (currentTime - lastTapTime < 300) {
                                // DOUBLE TAP: Translate
                                handler.removeCallbacks(singleTapRunnable); // Cancel the single tap
                                handleDoubleClickTranslate();
                                lastTapTime = 0; // Reset timer
                            } else {
                                // SINGLE TAP: Wait 300ms before opening apps
                                lastTapTime = currentTime;
                                handler.postDelayed(singleTapRunnable, 300);
                            }
                        } else if (mode == 2 && appsVisible) {
                            for (int i = 0; i < 7; i++) {
                                float angle = (float)(2 * Math.PI / 7 * i) + rotation;
                                float ix = cx + orbitR * (float)Math.cos(angle);
                                float iy = cy + orbitR * (float)Math.sin(angle);
                                if (Math.hypot(e.getX() - ix, e.getY() - iy) < iconR * 1.5f) { 
                                    handleIconTap(i); 
                                    break; 
                                }
                            }
                        }
                    } else if (mode == 1) {
                        snapToEdge();
                    }
                    mode = 0; 
                    return true;
            }
            return false;
        }

        void snapToEdge() {
            int screenW = getResources().getDisplayMetrics().widthPixels;
            int currentWidth = boardParams.width; // USE THE WINDOW WIDTH
            int centerX = boardParams.x + (currentWidth / 2);
            
            if (centerX < screenW / 2) {
                boardParams.x = -(currentWidth / 2); 
            } else {
                boardParams.x = screenW - (currentWidth / 2);
            }
            wm.updateViewLayout(this, boardParams);
        }

        void handleDoubleClickTranslate() {
            Intent intent = new Intent("GRAB_SCREEN_TEXT");
            sendBroadcast(intent);
            
            if (translationOverlay == null) {
                showTranslationOverlay("Reading screen text... Please wait.");
            }
        }

        void handleIconTap(int idx) {
            String pkg = packages.get(idx);
            
            // 1. CHECK IF IT'S THE CALCULATOR
            if ("__CALCULATOR__".equals(pkg)) {
                toggleApps(false);
                FloatingService.this.showVpnPopup();
                return;
            }
            
            // 2. OPEN NORMAL APPS
            if (pkg != null) {
                toggleApps(false);

                Intent launchIntent = getPackageManager().getLaunchIntentForPackage(pkg);
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    try {
                        ActivityOptions options = ActivityOptions.makeBasic();
                        int sw = getResources().getDisplayMetrics().widthPixels;
                        int sh = getResources().getDisplayMetrics().heightPixels;
                        
                        int left = boardParams.x + dp(60);
                        int top = boardParams.y;
                        if (left + (sw/2) > sw) left = boardParams.x - (sw/2);
                        
                        int right = left + (int) (sw * 0.8d);
                        int bottom = top + (int) (sh * 0.7d);
                        
                        options.setLaunchBounds(new Rect(left, top, right, bottom));
                        Bundle bundle = options.toBundle();
                        bundle.putInt("android.activity.windowingMode", 5);
                        startActivity(launchIntent, bundle);
                    } catch (Exception e) {
                        startActivity(launchIntent);
                    }
                } else {
                    Toast.makeText(FloatingService.this, "App not found", Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    private BroadcastReceiver textReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String rawText = intent.getStringExtra("text");
            if (rawText == null || rawText.trim().isEmpty()) {
                showTranslationOverlay("Error: Could not read text.\nMake sure Accessibility is ON and active.");
                return;
            }
            
            showTranslationOverlay("Translating...");
            
            new Thread(() -> {
                String targetLang = prefs.getString("lang", "en"); 
                String translated = translateText(rawText, targetLang);
                
                handler.post(() -> {
                    showTranslationOverlay(translated);
                });
            }).start();
        }
    };

        String translateText(String text, String targetLang) {
        try {
            if (text.length() > 1500) text = text.substring(0, 1500);

            // CHANGED TO CLIENTS5 GOOGLE SERVER
            String urlStr = "https://clients5.google.com/translate_a/single?client=gtx&sl=auto&tl=" 
                    + targetLang + "&dt=t&q=" + URLEncoder.encode(text, "UTF-8");
            
            URL url = new URL(urlStr);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");
            
            // ADDED TIMEOUTS SO IT DOESN'T FREEZE
            conn.setConnectTimeout(15000); 
            conn.setReadTimeout(15000);

            BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();

            JSONArray jsonArray = new JSONArray(response.toString());
            JSONArray translations = jsonArray.getJSONArray(0);
            
            StringBuilder finalText = new StringBuilder();
            for (int i = 0; i < translations.length(); i++) {
                finalText.append(translations.getJSONArray(i).getString(0)).append("\n");
            }
            return finalText.toString().trim();
            
        } catch (Exception e) {
            return "Translation failed. Check internet connection.\nError: " + e.getMessage();
        }
        }

    class GlowColumn extends LinearLayout {
        public GlowColumn(Context context) {
            super(context);
            setOrientation(VERTICAL);
            // VERY TIGHT PADDING
            setPadding(dp(4), dp(2), dp(4), dp(2)); 
            
            GradientDrawable shape = new GradientDrawable();
            shape.setShape(GradientDrawable.RECTANGLE);
            shape.setColor(Color.parseColor("#EE000000")); 
            shape.setCornerRadius(dp(10));
            setBackground(shape);
        }
    }

    void setupTimeColumn() {
        GlowColumn layout = new GlowColumn(this);

        String[] labels = {"IN: ", "PK: ", "MG: ", "PH: ", "US: "};
        for(int i=0; i<5; i++) {
            TextView tv = new TextView(this);
            tv.setTextColor(Color.WHITE);
            // SMALLER TEXT SIZE FOR TIGHT FIT
            tv.setTextSize(11f); 
            tv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            if(i > 0) tv.setPadding(0, 1, 0, 0); // MINIMAL PADDING BETWEEN ROWS
            tv.setTag(labels[i]);
            layout.addView(tv);
        }

        timeParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ? 
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : 
                    WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
        );
        
        timeParams.gravity = Gravity.TOP | Gravity.START;
        timeParams.x = dp(10);
        timeParams.y = dp(50);

        timeColumn = layout;
        
        try {
            wm.addView(timeColumn, timeParams);
        } catch (Exception e) {
            e.printStackTrace();
        }

        layout.setOnTouchListener(new View.OnTouchListener() {
            int startX, startY; float downRawX, downRawY;
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    startX = timeParams.x; startY = timeParams.y;
                    downRawX = e.getRawX(); downRawY = e.getRawY();
                    return true;
                } else if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    timeParams.x = startX + (int)(e.getRawX() - downRawX);
                    timeParams.y = startY + (int)(e.getRawY() - downRawY);
                    wm.updateViewLayout(v, timeParams);
                    return true;
                }
                return false;
            }
        });
    }

    void showTranslationOverlay(String text) {
        if (translationOverlay == null) {
            translationOverlay = new ScrollView(this);
            translationOverlay.setBackgroundColor(Color.parseColor("#EE000000")); 
            translationOverlay.setPadding(dp(20), dp(20), dp(20), dp(20));

            translationText = new TextView(this);
            translationText.setTextColor(Color.WHITE);
            translationText.setTextSize(16f);
            translationOverlay.addView(translationText);

            translationParams = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ? 
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : 
                        WindowManager.LayoutParams.TYPE_PHONE,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
            );
            translationParams.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            translationParams.y = dp(100);

            translationOverlay.setOnTouchListener((v, event) -> {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    removeTranslationOverlay();
                    return true;
                }
                return false;
            });

            try {
                wm.addView(translationOverlay, translationParams);
            } catch (Exception e) {
                Toast.makeText(this, "Need overlay permission", Toast.LENGTH_SHORT).show();
            }
        }
        
        translationText.setText(text);
    }

    void removeTranslationOverlay() {
        if (translationOverlay != null) {
            try { wm.removeView(translationOverlay); } catch (Exception ignored) {}
            translationOverlay = null;
        }
    }
    void showCalculator() {
        if (calculatorOverlay != null) return;

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#222222"));
        root.setPadding(dp(10), dp(10), dp(10), dp(10));

        final LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        
        TextView title = new TextView(this);
        title.setText("Calculator");
        title.setTextColor(Color.WHITE);
        title.setTextSize(16f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        header.addView(title, titleParams);

        TextView closeBtn = new TextView(this);
        closeBtn.setText("X");
        closeBtn.setTextColor(Color.RED);
        closeBtn.setTextSize(18f);
        closeBtn.setTypeface(Typeface.DEFAULT_BOLD);
        closeBtn.setPadding(dp(10), 0, dp(10), 0);
        closeBtn.setOnClickListener(v -> {
            try { wm.removeView(calculatorOverlay); } catch (Exception e) {}
            calculatorOverlay = null;
        });
        header.addView(closeBtn);
        // MAKE THE CALCULATOR DRAGGABLE
        header.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY;
            int originalX, originalY;
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = event.getRawX();
                        downY = event.getRawY();
                        originalX = calcParams.x;
                        originalY = calcParams.y;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        calcParams.x = originalX + (int) (event.getRawX() - downX);
                        calcParams.y = originalY + (int) (event.getRawY() - downY);
                        wm.updateViewLayout(calculatorOverlay, calcParams);
                        return true;
                }
                return false;
            }
        });
        root.addView(header);

        TextView display = new TextView(this);
        display.setTextSize(30f);
        display.setTextColor(Color.WHITE);
        display.setGravity(Gravity.END);
        display.setText("0");
        display.setPadding(0, dp(10), 0, dp(10));
        root.addView(display);

        final String[] currentInput = {""};
        final String[] operator = {""};
        final double[] firstOperand = {0};
        final boolean[] isNewInput = {true};

        // Define rows of buttons
        String[][] rows = {
                {"%", "C", "DEL", "/"},
                {"7", "8", "9", "*"},
                {"4", "5", "6", "-"},
                {"1", "2", "3", "+"},
                {"0", ".", "="}
        };

        for (int r = 0; r < rows.length; r++) {
            LinearLayout rowLayout = new LinearLayout(this);
            rowLayout.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
            rowLayout.setLayoutParams(rowParams);

            for (int c = 0; c < rows[r].length; c++) {
                String text = rows[r][c];
                Button btn = new Button(this);
                btn.setText(text);
                btn.setTextSize(16f);
                btn.setTextColor(Color.WHITE);
                btn.setPadding(0, 0, 0, 0);

                if (text.equals("=")) {
                    btn.setBackgroundColor(Color.parseColor("#4CAF50")); // Green
                } else if (text.matches("[+\\-*/%]") || text.equals("C") || text.equals("DEL")) {
                    btn.setBackgroundColor(Color.parseColor("#555555")); // Dark Gray
                } else {
                    btn.setBackgroundColor(Color.parseColor("#333333")); // Light Gray
                }

                LinearLayout.LayoutParams btnParams;
                if (text.equals("=") && r == 4) {
                    btnParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 2f);
                } else {
                    btnParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                }
                btnParams.setMargins(dp(2), dp(2), dp(2), dp(2));
                btn.setLayoutParams(btnParams);

                btn.setOnClickListener(v -> {
                    String t = btn.getText().toString();
                    if (t.equals("C")) {
                        currentInput[0] = ""; operator[0] = ""; firstOperand[0] = 0;
                        display.setText("0"); isNewInput[0] = true;
                    } else if (t.equals("DEL")) {
                        if (currentInput[0].length() > 0) {
                            currentInput[0] = currentInput[0].substring(0, currentInput[0].length() - 1);
                            display.setText(currentInput[0].isEmpty() ? "0" : currentInput[0]);
                        }
                    } else if (t.equals("=")) {
                        if (!currentInput[0].isEmpty() && !operator[0].isEmpty()) {
                            double second = Double.parseDouble(currentInput[0]);
                            double res = 0;
                            switch (operator[0]) {
                                case "+": res = firstOperand[0] + second; break;
                                case "-": res = firstOperand[0] - second; break;
                                case "*": res = firstOperand[0] * second; break;
                                case "/": res = second != 0 ? firstOperand[0] / second : 0; break;
                            }
                            if (res == (long) res) {
                                display.setText(String.format("%d", (long) res));
                                currentInput[0] = String.format("%d", (long) res);
                            } else {
                                display.setText(String.valueOf(res));
                                currentInput[0] = String.valueOf(res);
                            }
                            operator[0] = ""; isNewInput[0] = true;
                        }
                    } else if (t.equals("%")) {
                        if (!currentInput[0].isEmpty()) {
                            double val = Double.parseDouble(currentInput[0]) / 100.0;
                            currentInput[0] = String.valueOf(val); display.setText(currentInput[0]);
                        }
                    } else if (t.matches("[+\\-*/]")) {
                        if (!currentInput[0].isEmpty()) {
                            firstOperand[0] = Double.parseDouble(currentInput[0]);
                            operator[0] = t; isNewInput[0] = true;
                        }
                    } else {
                        if (isNewInput[0]) { currentInput[0] = t; isNewInput[0] = false; }
                        else { currentInput[0] += t; }
                        display.setText(currentInput[0]);
                    }
                });

                rowLayout.addView(btn);
            }
            root.addView(rowLayout);
        }

        calcParams = new WindowManager.LayoutParams(
                dp(240), dp(320), 
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ? 
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : 
                    WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );
        calcParams.gravity = Gravity.TOP | Gravity.START;
        calcParams.x = dp(50); // Starting position X
        calcParams.y = dp(200); // Starting position Y

        calculatorOverlay = root;
        try {
            wm.addView(calculatorOverlay, calcParams);
        } catch (Exception e) {
            Toast.makeText(this, "Need overlay permission", Toast.LENGTH_SHORT).show();
        }
    }

    Runnable tick = new Runnable() {
        @Override public void run() {
            if (timeColumn != null) {
                LinearLayout layout = (LinearLayout) timeColumn;
                SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.US);
                String[] tz = {"Asia/Kolkata", "Asia/Karachi", "Indian/Antananarivo", "Asia/Manila", "America/New_York"};
                
                for(int i=0; i<5; i++) {
                    sdf.setTimeZone(TimeZone.getTimeZone(tz[i]));
                    TextView tv = (TextView) layout.getChildAt(i);
                    tv.setText(tv.getTag().toString() + sdf.format(new Date()));
                }
            }
            handler.postDelayed(this, 1000);
        }
        }; // <-- This closes the tick Runnable

    void showVpnPopup() {
        View popupView = android.view.LayoutInflater.from(this).inflate(R.layout.dialog_vpn, null);

        int width = WindowManager.LayoutParams.WRAP_CONTENT;
        int height = WindowManager.LayoutParams.WRAP_CONTENT;
        boolean focusable = true;
        final android.widget.PopupWindow popupWindow = new android.widget.PopupWindow(popupView, width, height, focusable);

        popupWindow.showAtLocation(boardView, Gravity.CENTER, 0, 0);

        android.widget.RadioGroup rgCountries = popupView.findViewById(R.id.rg_countries);
        Button btnActivate = popupView.findViewById(R.id.btn_activate_vpn);
        Button btnDisconnect = popupView.findViewById(R.id.btn_disconnect_vpn);

                                // 👇 ACTIVATE BUTTON LOGIC 👇
                btnActivate.setOnClickListener(v -> {
            // 👇 DEBUG TOAST 1 👇
            Toast.makeText(this, "Button Clicked!", Toast.LENGTH_SHORT).show();

            int selectedId = rgCountries.getCheckedRadioButtonId();
            String selectedCountry = "";
            if (selectedId == R.id.rb_india) selectedCountry = "INDIA";
            else if (selectedId == R.id.rb_mexico) selectedCountry = "MEXICO";
            else if (selectedId == R.id.rb_singapore) selectedCountry = "SINGAPORE";
            else if (selectedId == R.id.rb_pakistan) selectedCountry = "PAKISTAN";

            Intent prepareIntent = android.net.VpnService.prepare(this);
            if (prepareIntent != null) {
                // 👇 DEBUG TOAST 2 👇
                Toast.makeText(this, "Permission needed! Opening popup...", Toast.LENGTH_LONG).show();
                prepareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(prepareIntent);
                popupWindow.dismiss();
                return;
            }

            // 👇 DEBUG TOAST 3 👇
            Toast.makeText(this, "Starting Service for " + selectedCountry, Toast.LENGTH_SHORT).show();
            Intent vpnIntent = new Intent(this, MyVpnService.class);
            vpnIntent.putExtra("COUNTRY", selectedCountry);
            startService(vpnIntent);
            
            popupWindow.dismiss();
        });

            // If permission is already granted, start the service
            Intent vpnIntent = new Intent(this, MyVpnService.class);
            vpnIntent.putExtra("COUNTRY", selectedCountry);
            startService(vpnIntent);
            
            Toast.makeText(this, "Connecting to " + selectedCountry + "...", Toast.LENGTH_SHORT).show();
            popupWindow.dismiss();
        });

        // 👇 DISCONNECT BUTTON LOGIC (ADD THIS RIGHT BELOW THE ACTIVATE BUTTON) 👇
        btnDisconnect.setOnClickListener(v -> {
            // 1. Send the polite disconnect signal
            Intent vpnIntent = new Intent(this, MyVpnService.class);
            vpnIntent.setAction("DISCONNECT");
            startService(vpnIntent);

            // 2. FORCE KILL the VPN service just to be sure
            stopService(new Intent(this, MyVpnService.class));
            
                        Toast.makeText(this, "VPN Disconnected", Toast.LENGTH_SHORT).show();
            popupWindow.dismiss();
        });
    } // 👈 This closes the showVpnPopup() method (Line 848)

} // 👈 THIS IS THE FINAL BRACKET FOR THE CLASS. There should be NOTHING below this line.
