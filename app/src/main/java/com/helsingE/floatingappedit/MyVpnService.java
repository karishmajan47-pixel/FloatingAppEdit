package com.helsingE.floatingappedit;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.net.VpnService;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.widget.Toast;
import com.wireguard.android.backend.Backend;
import com.wireguard.android.backend.GoBackend;
import com.wireguard.android.backend.Tunnel;
import com.wireguard.config.Config;

public class MyVpnService extends VpnService {
    
    private Backend backend;
    private Tunnel currentTunnel;

    @Override
    public void onCreate() {
        super.onCreate();
        backend = new GoBackend(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // 1. Keep the VPN alive in the background
        String chId = "vpn_channel";
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(chId, "VPN Service", NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(ch);
        }
        Notification.Builder b = (Build.VERSION.SDK_INT >= 26) ? new Notification.Builder(this, chId) : new Notification.Builder(this);
        b.setContentTitle("HelsingDada VPN").setContentText("VPN is active").setSmallIcon(android.R.drawable.ic_lock_lock).setOngoing(true);
        startForeground(2, b.build());

        if (intent != null) {
            String action = intent.getAction();
            
                        if ("DISCONNECT".equals(action)) {
                try {
                    if (currentTunnel != null) {
                        backend.setState(currentTunnel, Tunnel.State.DOWN, null);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                // Force the service and notification to die no matter what
                Toast.makeText(this, "VPN Disconnected", Toast.LENGTH_SHORT).show();
                stopForeground(true);
                stopSelf();
                return START_NOT_STICKY;
            }

            String selectedCountry = intent.getStringExtra("COUNTRY");
            String configToUse = "";

                        String selectedCountry = intent.getStringExtra("COUNTRY");
            
            if (selectedCountry != null && !selectedCountry.isEmpty()) {
                // 👇 RUN CONNECTION ON BACKGROUND THREAD 👇
                new Thread(() -> {
                    try {
                        // 1. Download the latest config directly from your GitHub Repo
                        // Replace YOUR_USERNAME and YOUR_REPO with your actual GitHub details
                        String rawUrl = "https://raw.githubusercontent.com/karishmajan47-pixel/HelsingSMS/main/app/src/main/assets/configs/" + selectedCountry.toLowerCase() + ".conf";
                        
                        okhttp3.OkHttpClient client = new okhttp3.OkHttpClient();
                        okhttp3.Request request = new okhttp3.Request.Builder().url(rawUrl).build();
                        okhttp3.Response response = client.newCall(request).execute();
                        
                        if (!response.isSuccessful() || response.body() == null) {
                            throw new Exception("Could not download config for " + selectedCountry);
                        }

                        String finalConfigText = response.body().string();

                        // 2. Parse the downloaded config
                        Config config = Config.parse(new java.io.BufferedReader(new java.io.StringReader(finalConfigText)));

                        currentTunnel = new Tunnel() {
                            @Override public String getName() { return "HelsingVPN"; }
                            @Override public void onStateChange(State newState) { }
                        };

                        // 3. Connect
                        backend.setState(currentTunnel, Tunnel.State.UP, config);
                        
                        new Handler(Looper.getMainLooper()).post(() ->
                                Toast.makeText(this, "VPN CONNECTED to " + selectedCountry, Toast.LENGTH_SHORT).show()
                        );

                    } catch (Exception e) {
                        new Handler(Looper.getMainLooper()).post(() ->
                                Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show()
                        );
                        e.printStackTrace();
                    }
                }).start();
            }
        }
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return super.onBind(intent);
    }
}
