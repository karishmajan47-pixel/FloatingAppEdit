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
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MyVpnService {
    private static GoBackend backend;
    private static Tunnel currentTunnel;
    private static final ExecutorService executor = Executors.newSingleThreadExecutor();

        private static final String GITHUB_RAW_BASE =
            "https://raw.githubusercontent." + "com/karishmajan47-pixel/FloatingAppEdit/main/app/src/main/assets/configs/";


    public static void connect(Context context, String configFileName) {
        Handler mainHandler = new Handler(Looper.getMainLooper());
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

                Config config;
                String source;
                try {
                    URL url = new URL(GITHUB_RAW_BASE + configFileName);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(5000);
                    conn.setReadTimeout(5000);
                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    config = Config.parse(reader);
                    reader.close();
                    source = "GitHub";
                } catch (Exception netEx) {
                    InputStream is = context.getAssets().open("configs/" + configFileName);
                    BufferedReader reader = new BufferedReader(new InputStreamReader(is));
                    config = Config.parse(reader);
                    reader.close();
                    source = "Local APK";
                }

                Tunnel.State state = backend.setState(currentTunnel, Tunnel.State.UP, config);
                String finalSource = source;
                mainHandler.post(() ->
                    Toast.makeText(
                        context.getApplicationContext(),
                        "VPN " + state + " (" + finalSource + ")",
                        Toast.LENGTH_LONG
                    ).show()
                );
            } catch (Throwable e) {
                e.printStackTrace();
                mainHandler.post(() ->
                    Toast.makeText(
                        context.getApplicationContext(),
                        "VPN Error: " + e.getClass().getSimpleName() + " - " + e.getMessage(),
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
            } catch (Throwable e) {
                e.printStackTrace();
            }
        });
    }
}
