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

            // 👇 ALL 4 COUNTRIES ARE NOW ADDED HERE 👇
            if ("INDIA".equals(selectedCountry)) {
                configToUse = "[Interface]\nAddress = 192.168.6.66/32\nDNS = 1.1.1.1,8.8.8.8\nPrivateKey = SMmKEoLqksU41ENkzcSlxm8zQ002n4RTxkt00c75T0M=\n\n[Peer]\nPublicKey=i22ZBHxMIW3RJ5wWiqPKF/Npe8O5uAHNiYz7/SIRKiU=\nAllowedIPs = 0.0.0.0/0, ::/0\nEndpoint = in10.vpnjantit.com:8888";
            } else if ("MEXICO".equals(selectedCountry)) {
                configToUse = "[Interface]\nAddress = 192.168.6.101/32\nDNS = 1.1.1.1,8.8.8.8\nPrivateKey = yMg/bGM1q6JHZnv2w23uaJ6kzKqO2AGGvws6ABxSe2c=\n\n[Peer]\nPublicKey=Y8GB4wjM2+7xpXlb86mgo8BJalzSR83HQLA3r2E/aAI=\nAllowedIPs = 0.0.0.0/0, ::/0\nEndpoint = mx1.vpnjantit.com:51820";
            } else if ("SINGAPORE".equals(selectedCountry)) {
                configToUse = "[Interface]\nAddress = 192.168.6.157/32\nDNS = 1.1.1.1,8.8.8.8\nPrivateKey = mHLwfPIfAvfjvlfSEnw/CxDLGM4xUVEdyOcj+Rsbb0c=\n\n[Peer]\nPublicKey=VzT2lFfjaWbn+zLzYgTLve0VjuZY0cQhG0fKLkLkeHA=\nAllowedIPs = 0.0.0.0/0, ::/0\nEndpoint = sg1.vpnjantit.com:1024";
            } else if ("PAKISTAN".equals(selectedCountry)) {
                configToUse = "[Interface]\nAddress = 192.168.6.185/32\nDNS = 1.1.1.1,8.8.8.8\nPrivateKey = yINhWZflIu533+h0T45iq9rPrSJG8aQR2aO0daOeKFQ=\n\n[Peer]\nPublicKey=Yx3upiEAjU4Ojp621cIjQ5dnLU640wSuUnThAMM4ig8=\nAllowedIPs = 0.0.0.0/0, ::/0\nEndpoint = pk2.vpnjantit.com:1024";
            }

            if (!configToUse.isEmpty()) {
                // 👇 CREATE A FINAL COPY OF THE CONFIG FOR THE THREAD 👇
                final String finalConfigText = configToUse;

                // 👇 RUN CONNECTION ON BACKGROUND THREAD 👇
                new Thread(() -> {
                    try {
                        Config config = Config.parse(new java.io.BufferedReader(new java.io.StringReader(finalConfigText)));

                        currentTunnel = new Tunnel() {
                            @Override public String getName() { return "HelsingVPN"; }
                            @Override public void onStateChange(State newState) { }
                        };

                        // Start the VPN
                        backend.setState(currentTunnel, Tunnel.State.UP, config);
                        
                        // Show success message on UI thread
                        new Handler(Looper.getMainLooper()).post(() ->
                                Toast.makeText(this, "VPN CONNECTED to " + selectedCountry, Toast.LENGTH_SHORT).show()
                        );

                    } catch (Exception e) {
                        // Show error message on UI thread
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
