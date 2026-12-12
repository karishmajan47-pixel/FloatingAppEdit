package com.helsingE.floatingappedit;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import com.wireguard.android.backend.GoBackend;
import com.wireguard.android.backend.Tunnel;
import com.wireguard.config.Config;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MyVpnService {
    private static GoBackend backend;
    private static Tunnel currentTunnel;
    private static final ExecutorService executor = Executors.newSingleThreadExecutor();

    public static void connect(Context context, String configFileName) {
        executor.execute(() -> {
            try {
                if (backend == null) {
                    backend = new GoBackend(context.getApplicationContext());
                }
                if (currentTunnel == null) {
                    currentTunnel = new Tunnel() {
                        @Override
                        public String getName() { return "FloatingVPN"; }
                        @Override
                        public void onStateChange(State newState) {}
                    };
                }

                InputStream is = context.getAssets().open("configs/" + configFileName);
                BufferedReader reader = new BufferedReader(new InputStreamReader(is));
                Config config = Config.parse(reader);
                reader.close();

                backend.setState(currentTunnel, Tunnel.State.UP, config);
            } catch (Exception e) {
                e.printStackTrace();
                new Handler(Looper.getMainLooper()).post(() ->
                    Toast.makeText(
                        context.getApplicationContext(),
                        "VPN Error: " + e.getMessage(),
                        Toast.LENGTH_LONG
                    ).show()
                );
            }
        });
    }

    public static void disconnect() {
        executor.execute(() -> {
            try {
                if (backend != null && currentTunnel != null) {
                    backend.setState(currentTunnel, Tunnel.State.DOWN, null);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }
}
