                new Thread(() -> {
                    try {
                        // 👇 NEW VALIDATED CONFIG 👇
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

                        // Connect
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
