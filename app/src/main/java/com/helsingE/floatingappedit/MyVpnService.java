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
        // 👇 DEBUG TOAST 1 👇
        Toast.makeText(this, "VPN Service Started!", Toast.LENGTH_SHORT).show();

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
                Toast.makeText(this, "VPN Disconnected", Toast.LENGTH_SHORT).show();
                stopForeground(true);
                stopSelf();
                return START_NOT_STICKY;
            }

            String selectedCountry = intent.getStringExtra("COUNTRY");
            
            if (selectedCountry != null && !selectedCountry.isEmpty()) {
                new Thread(() -> {
                    try {
                        // 👇 HARDCODED VALIDATED CONFIG 👇
                        String finalConfigText = 
                                "[Interface]\n" +
                                "PrivateKey = yAnz5TF+lXXJte14tji3zlMNq+hd2rYUIgJBgB3fBmk=\n" +
                                "Address = 172.16.0.2/32\n" +
                                "DNS = 1.1.1.1\n" +
                                "\n" +
                                "[Peer]\n" +
                                "PublicKey = xTIBA5rboUvnH4htodjb6e697QjLERt1NAB4mZqp8Dg=\n" +
                                "AllowedIPs = 0.0.0.0/0\n" +
                                "Endpoint = 162.159.192.1:2408\n";

                        Config config = Config.parse(new java.io.BufferedReader(new java.io.StringReader(finalConfigText)));

                        currentTunnel = new Tunnel() {
                            @Override public String getName() { return "HelsingVPN"; }
                            @Override public void onStateChange(State newState) { }
                        };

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
} // 👈 THIS IS THE FINAL BRACKET. DO NOT ADD ANYTHING BELOW THIS.
