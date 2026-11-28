import requests
import os

os.makedirs("app/src/main/assets/configs", exist_ok=True)

# Register a new WARP device
url = "https://api.cloudflareclient.com/v0a2158/reg"
headers = {"User-Agent": "okhttp/3.12.1", "CF-Client-Version": "a-6.11-2223"}
response = requests.post(url, headers=headers, json={"install_id": "", "tos": "2020-09-01T00:00:00.000Z", "key": "", "fcm_token": "", "type": "Android", "locale": "en_US"})
data = response.json()

# Extract keys
private_key = data["config"]["interface"]["private_key"]
address_v4 = data["config"]["interface"]["addresses"]["v4"]
address_v6 = data["config"]["interface"]["addresses"]["v6"]
public_key = data["config"]["peers"][0]["public_key"]
endpoint = data["config"]["peers"][0]["endpoint"]["host"]

# Create config text
config_text = f"""[Interface]
PrivateKey = {private_key}
Address = {address_v4}/32, {address_v6}/128
DNS = 1.1.1.1, 1.0.0.1

[Peer]
PublicKey = {public_key}
AllowedIPs = 0.0.0.0/0, ::/0
Endpoint = {endpoint}:2408
"""

# Save it to all 4 country files (since WARP ignores country choice)
for country in ["INDIA", "MEXICO", "SINGAPORE", "PAKISTAN"]:
    with open(f"app/src/main/assets/configs/{country.lower()}.conf", "w") as f:
        f.write(config_text)
    print(f"✅ Generated WARP config for {country}")
