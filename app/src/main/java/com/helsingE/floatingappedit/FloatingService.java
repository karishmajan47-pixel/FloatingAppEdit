package com.helsingE.floatingappedit;

import android.app.ActivityOptions;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.net.Uri;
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
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;

public class FloatingService extends Service {
    
    // ADD THESE TWO LINES HERE:
    private WindowManager wm;
    private View floatingView;
    
    // (Keep whatever other variables you already have below, like wm, prefs, handler)
    
    BoardView boardView;
    WindowManager.LayoutParams boardParams;
    View timeColumn;
    WindowManager.LayoutParams timeParams;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        startForegroundWithNotification();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        prefs = getSharedPreferences("FloatingApps", 0);
        
        setupBoard();
        setupTimeColumn();
        handler.postDelayed(tick, 500);
    }

    @Override public int onStartCommand(Intent i, int f, int s) { return START_STICKY; }

    @Override public void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        if (boardView != null) try { wm.removeView(boardView); } catch (Exception ignored) {}
        if (timeColumn != null) try { wm.removeView(timeColumn); } catch (Exception ignored) {}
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
        b.setContentTitle("Floating App").setContentText("Running").setSmallIcon(android.R.drawable.ic_menu_compass).setOngoing(true);
        startForeground(1, b.build());
    }

    void setupBoard() {
        boardView = new BoardView(this);
        int size = dp(240); 
        boardParams = new WindowManager.LayoutParams(
                size, size,
                Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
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
        boolean appsVisible = true; // Auto-hide toggle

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
        }

        void reloadIcons() {
            icons.clear(); packages.clear();
            PackageManager pm = getPackageManager();
            Set<String> sel = prefs.getStringSet("selected_apps", new java.util.HashSet<String>());
            List<String> pkgList = new ArrayList<>(sel);
            
            for (int i = 0; i < 5; i++) {
                if (i < pkgList.size()) {
                    String pkg = pkgList.get(i);
                    try { icons.add(pm.getApplicationIcon(pkg)); packages.add(pkg); }
                    catch (Exception e) { icons.add(null); packages.add(null); }
                } else { icons.add(null); packages.add(null); }
            }
            icons.add(null); packages.add("__TRANS__");
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            
            float hue = (System.currentTimeMillis() / 15f) % 360f;
            int c1 = Color.HSVToColor(new float[]{hue, 1f, 1f});
            int c2 = Color.HSVToColor(new float[]{(hue + 120) % 360, 1f, 1f});
            int c3 = Color.HSVToColor(new float[]{(hue + 240) % 360, 1f, 1f});
            RadialGradient rg = new RadialGradient(cx, cy, ballR, new int[]{c1, c2, c3}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP);
            ballPaint.setShader(rg);
            canvas.drawCircle(cx, cy, ballR, ballPaint);
            ballPaint.setShader(null);

            if (appsVisible) {
                canvas.drawCircle(cx, cy, orbitR, ringPaint);
                for (int i = 0; i < 6; i++) {
                    float angle = (float)(2 * Math.PI / 6 * i) + rotation;
                    float x = cx + orbitR * (float)Math.cos(angle);
                    float y = cy + orbitR * (float)Math.sin(angle);

                    if (i == 5) {
                        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
                        tp.setColor(Color.parseColor("#00BCD4"));
                        canvas.drawCircle(x, y, iconR, tp);
                        textPaint.setTextSize(iconR * 1.1f);
                        canvas.drawText("文", x, y + iconR * 0.4f, textPaint);
                    } else {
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
            }
            postInvalidateDelayed(50); 
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    startParamX = boardParams.x; startParamY = boardParams.y;
                    downRawX = e.getRawX(); downRawY = e.getRawY();
                    downTime = System.currentTimeMillis(); moved = false;
                    
                    float dx = e.getX() - cx, dy = e.getY() - cy;
                    float dist = (float)Math.hypot(dx, dy);
                    
                    if (dist < ballR + dp(5)) {
                        mode = 1; // Touch center to drag
                    } else {
                        mode = 2; // Touch anywhere else to spin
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
                                handleDoubleClickTranslate();
                                lastTapTime = 0;
                            } else {
                                lastTapTime = currentTime;
                                // Show apps on single tap
                                appsVisible = true;
                                invalidate();
                                hideAppsAfterDelay();
                            }
                        } else if (mode == 2) {
                            for (int i = 0; i < 6; i++) {
                                float angle = (float)(2 * Math.PI / 6 * i) + rotation;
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

        void hideAppsAfterDelay() {
            handler.removeCallbacksAndMessages(null);
            handler.postDelayed(new Runnable() {
                @Override public void run() {
                    appsVisible = false;
                    invalidate();
                }
            }, 5000); // Apps disappear after 5 seconds
        }

        void snapToEdge() {
            int screenW = getResources().getDisplayMetrics().widthPixels;
            int centerX = boardParams.x + getWidth() / 2;
            
            if (centerX < screenW / 2) {
                boardParams.x = -getWidth() / 2; 
            } else {
                boardParams.x = screenW - getWidth() / 2;
            }
            wm.updateViewLayout(this, boardParams);
        }

        void handleDoubleClickTranslate() {
            String lang = prefs.getString("lang", "en");
            Toast.makeText(FloatingService.this, "Grabbing screen text...", Toast.LENGTH_SHORT).show();
            
            // Since the Accessibility Service is a separate entity, we open the translator
            try {
                Intent i = new Intent(Intent.ACTION_TRANSLATE);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Exception e) {
                try {
                    Intent web = new Intent(Intent.ACTION_VIEW, Uri.parse("https://translate.google.com/#auto/" + (lang.equals("ur") ? "ur" : "en")));
                    web.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(web);
                } catch (Exception e2) {
                    Toast.makeText(FloatingService.this, "No translation app installed", Toast.LENGTH_SHORT).show();
                }
            }
        }

        void handleIconTap(int idx) {
            String pkg = packages.get(idx);
            if ("__TRANS__".equals(pkg)) {
                handleDoubleClickTranslate();
            } else if (pkg != null) {
                appsVisible = false; // Hide apps when opening a new app
                invalidate();
                
                Intent launchIntent = getPackageManager().getLaunchIntentForPackage(pkg);
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    try {
                        ActivityOptions options = ActivityOptions.makeBasic();
                        int sw = getResources().getDisplayMetrics().widthPixels;
                        int sh = getResources().getDisplayMetrics().heightPixels;
                        int left = (int) (sw * 0.05d);
                        int top = (int) (sh * 0.10d);
                        int right = (int) (sw * 0.95d);
                        int bottom = (int) (sh * 0.60d);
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

    class GlowColumn extends LinearLayout {
        Paint bgPaint, glowPaint1, glowPaint2;
        public GlowColumn(Context context) {
            super(context);
            setOrientation(VERTICAL);
            setPadding(dp(15), dp(15), dp(15), dp(15));
            bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            bgPaint.setColor(Color.parseColor("#DD000000")); 
            glowPaint1 = new Paint(Paint.ANTI_ALIAS_FLAG);
            glowPaint1.setStyle(Paint.Style.STROKE);
            glowPaint1.setStrokeWidth(dp(8));
            glowPaint1.setAlpha(100); 
            glowPaint2 = new Paint(Paint.ANTI_ALIAS_FLAG);
            glowPaint2.setStyle(Paint.Style.STROKE);
            glowPaint2.setStrokeWidth(dp(3)); 
        }
        @Override protected void onDraw(Canvas canvas) {
            float rad = dp(12);
            RectF r = new RectF(dp(4), dp(4), getWidth() - dp(4), getHeight() - dp(4));
            canvas.drawRoundRect(r, rad, rad, bgPaint);
            canvas.drawRoundRect(r, rad, rad, glowPaint1);
            canvas.drawRoundRect(r, rad, rad, glowPaint2);
            super.onDraw(canvas);
        }
    }

    void setupTimeColumn() {
        GlowColumn layout = new GlowColumn(this);
        
        handler.post(new Runnable() {
            float hue = 0;
            @Override public void run() {
                hue = (hue + 4) % 360;
                int color = Color.HSVToColor(new float[]{hue, 1f, 1f});
                layout.glowPaint1.setColor(color);
                layout.glowPaint2.setColor(color);
                layout.invalidate();
                handler.postDelayed(this, 50);
            }
        });

        String[] labels = {"IN: ", "PK: ", "MG: ", "PH: ", "US: "};
        for(int i=0; i<5; i++) {
            TextView tv = new TextView(this);
            tv.setTextColor(Color.WHITE);
            tv.setTextSize(13f);
            tv.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            if(i > 0) tv.setPadding(0, dp(6), 0, 0);
            tv.setTag(labels[i]);
            layout.addView(tv);
        }

        // THIS GOES IN YOUR ANDROID PROJECT (Java/Kotlin file)  // NOT in the android.yml file
		
		WindowManager.LayoutParams params = new WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ? 
            Window Manager.LayoutParams.TYPE_APPLICATION_OVERLAY : 
            wm.LayoutParams.TYPE_PHONE,
        wm.LayoutParams.FLAG_NOT_FOCUSABLE, // <--- THIS IS THE MAGIC FIX
        PixelFormat.TRANSLUCENT
);
        WindowManager.addView(floatingView, params);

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
    };
                        }
