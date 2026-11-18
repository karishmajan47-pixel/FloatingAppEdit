package com.helsingE.floatingappedit;

import android.content.Intent;
import android.net.VpnService;
import android.os.IBinder;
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
        // Initialize the WireGuard backend
        backend = new GoBackend(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            String action = intent.getAction();
            
            // 1. Handle Disconnect
            if ("DISCONNECT".equals(action)) {
                if (currentTunnel != null) {
                    try {
                        backend.setState(currentTunnel, Tunnel.State.DOWN, null);
                        Toast.makeText(this, "VPN Disconnected", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
                return START_NOT_STICKY;
            }

            // 2. Handle Connect
            String selectedCountry = intent.getStringExtra("COUNTRY");
            String configToUse = "";

            if ("INDIA".equals(selectedCountry)) {
                configToUse = "[Interface]\nAddress = 192.168.6.66/32\nDNS = 1.1.1.1,8.8.8.8\nPrivateKey = SMmKEoLqksU41ENkzcSlxm8zQ002n4RTxkt00c75T0M=\n\n[Peer]\nPublicKey=i22ZBHxMIW3RJ5wWiqPKF/Npe8O5uAHNiYz7/SIRKiU=\nAllowedIPs = 0.0.0.0/0, ::/0\nEndpoint = in10.vpnjantit.com:8888";
            } 
            // (You will add Mexico and Singapore here later)

            if (!configToUse.isEmpty()) {
                try {
                    Toast.makeText(this, "Connecting to " + selectedCountry + "...", Toast.LENGTH_SHORT).show();
                    
                    // Parse the text into a WireGuard Config object
                    Config config = Config.parse(new java.io.BufferedReader(new java.io.StringReader(configToUse)));

                    // Create a tunnel
                    currentTunnel = new Tunnel() {
                        @Override public String getName() { return "HelsingVPN"; }
                        @Override public void onStateChange(State newState) { }
                    };

                    // 🚀 START THE VPN
                    backend.setState(currentTunnel, Tunnel.State.UP, config);
                    Toast.makeText(this, "VPN CONNECTED!", Toast.LENGTH_SHORT).show();

                } catch (Exception e) {
                    Toast.makeText(this, "Connection Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    e.printStackTrace();
                }
            }
        }
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return super.onBind(intent);
    }
}
