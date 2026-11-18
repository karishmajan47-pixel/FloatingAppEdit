package com.helsingE.floatingappedit;

import android.content.Intent;
import android.net.VpnService;
import android.os.IBinder;
import android.widget.Toast;

public class MyVpnService extends VpnService {
    
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            
            // 1. Check if the user pressed "Disconnect"
            if ("DISCONNECT".equals(intent.getAction())) {
                Toast.makeText(this, "VPN Disconnected", Toast.LENGTH_SHORT).show();
                stopSelf(); // Stop the service
                return START_NOT_STICKY;
            }

            // 2. Check which country the user selected
            String selectedCountry = intent.getStringExtra("COUNTRY");
            String configToUse = "";

            if ("INDIA".equals(selectedCountry)) {
    configToUse = "[Interface]\nAddress = 192.168.6.66/32\nDNS = 1.1.1.1,8.8.8.8\nPrivateKey = SMmKEoLqksU41ENkzcSlxm8zQ002n4RTxkt00c75T0M=\n\n[Peer]\nPublicKey=i22ZBHxMIW3RJ5wWiqPKF/Npe8O5uAHNiYz7/SIRKiU=\nAllowedIPs = 0.0.0.0/0, ::/0\nEndpoint = in10.vpnjantit.com:8888";
} 
                
            } else if ("MEXICO".equals(selectedCountry)) {
                // 👇 PASTE YOUR REAL MEXICO CONFIG HERE LATER 👇
                configToUse = "[Interface]\nPrivateKey = YOUR_KEY\n[Peer]\nEndpoint = YOUR_IP:51820";
                
            } else if ("SINGAPORE".equals(selectedCountry)) {
                // 👇 PASTE YOUR REAL SINGAPORE CONFIG HERE LATER 👇
                configToUse = "[Interface]\nPrivateKey = YOUR_KEY\n[Peer]\nEndpoint = YOUR_IP:51820";
            }

            // 3. Connect to the VPN
            if (!configToUse.isEmpty()) {
                Toast.makeText(this, "Connecting to " + selectedCountry + "...", Toast.LENGTH_SHORT).show();
                // The actual WireGuard connection code will go here later!
            }
        }
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return super.onBind(intent);
    }
}
