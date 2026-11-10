// Inside MyVpnService.java

String configToUse = "";

// Get the country the user selected
String selectedCountry = intent.getStringExtra("COUNTRY");

if ("INDIA".equals(selectedCountry)) {
    // Paste your India WireGuard config here
    configToUse = "[Interface]\nPrivateKey = ...\n[Peer]\nEndpoint = 123.45.67.89:51820\n...";
    
} else if ("MEXICO".equals(selectedCountry)) {
    // Paste your Mexico WireGuard config here
    configToUse = "[Interface]\nPrivateKey = ...\n[Peer]\nEndpoint = 98.76.54.32:51820\n...";
    
} else if ("SINGAPORE".equals(selectedCountry)) {
    // Paste your Singapore WireGuard config here
    configToUse = "[Interface]\nPrivateKey = ...\n[Peer]\nEndpoint = 111.22.33.44:51820\n...";
}

// Now pass 'configToUse' to the WireGuard backend to connect!
