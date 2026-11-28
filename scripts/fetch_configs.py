import requests
import os

# Create the directory
os.makedirs("app/src/main/assets/configs", exist_ok=True)

# Using a known reliable public repository for free WireGuard configs
base_url = "https://raw.githubusercontent.com/OctoSpaceDev/FreeWireGuardConfigs/main/"

countries = {
    "INDIA": "India.conf",
    "SINGAPORE": "Singapore.conf",
    "MEXICO": "Mexico.conf",
    "PAKISTAN": "Pakistan.conf" 
}

for country, filename in countries.items():
    try:
        response = requests.get(base_url + filename, timeout=10)
        if response.status_code == 200 and "[Interface]" in response.text:
            with open(f"app/src/main/assets/configs/{country.lower()}.conf", "w") as f:
                f.write(response.text)
            print(f"✅ Successfully fetched {country}")
        else:
            print(f"❌ Failed to fetch {country}: Not found on server")
    except Exception as e:
        print(f"❌ Error fetching {country}: {e}")
