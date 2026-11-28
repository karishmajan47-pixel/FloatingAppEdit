import requests
import os

# Create the assets folder if it doesn't exist
os.makedirs("app/src/main/assets/configs", exist_ok=True)

# We use a public repository that constantly updates free WireGuard configs
# (If this specific URL dies, you just replace it with another public repo)
base_url = "https://raw.githubusercontent.com/roosterkid/openproxylist/main/"

countries = {
    "INDIA": "WG_IN_1.txt",
    "SINGAPORE": "WG_SG_1.txt",
    "MEXICO": "WG_MX_1.txt",
    "PAKISTAN": "WG_PK_1.txt" 
}

for country, filename in countries.items():
    try:
        # Fetch the config file
        response = requests.get(base_url + filename)
        if response.status_code == 200:
            # Save it to the app's assets folder
            with open(f"app/src/main/assets/configs/{country.lower()}.conf", "w") as f:
                f.write(response.text)
            print(f"Successfully fetched {country}")
        else:
            print(f"Failed to fetch {country}")
    except Exception as e:
        print(f"Error fetching {country}: {e}")
