import urllib.parse
import urllib.request
import json
from pathlib import Path

env_path = Path("scrapper/.env")

def read_env(path):
    values = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        values[key.strip()] = value.strip().strip('"').strip("'")
    return values

def check(name, url):
    try:
        with urllib.request.urlopen(url, timeout=20) as response:
            body = response.read().decode("utf-8")
            data = json.loads(body)
            items = data.get("items", [])
            print(f"{name}: OK http={response.status} items={len(items)}")
            if "quota_remaining" in data:
                print(f"{name}: quota_remaining={data['quota_remaining']}")
            return data
    except urllib.error.HTTPError as e:
        body = e.read().decode("utf-8", errors="replace")
        try:
            data = json.loads(body)
            print(
                f"{name}: FAIL http={e.code} "
                f"error_id={data.get('error_id')} "
                f"error_name={data.get('error_name')} "
                f"error_message={data.get('error_message')}"
            )
        except json.JSONDecodeError:
            print(f"{name}: FAIL http={e.code} body={body}")
    except Exception as e:
        print(f"{name}: FAIL {type(e).__name__}: {e}")

env = read_env(env_path)

key = env.get("STACKOVERFLOW_KEY", "")
token = env.get("STACKOVERFLOW_ACCESS_KEY", "")

print(f"STACKOVERFLOW_KEY present={bool(key)} length={len(key)}")
print(f"STACKOVERFLOW_ACCESS_KEY present={bool(token)} length={len(token)}")

print(key, token)

if key:
    escaped_key = urllib.parse.quote(key, safe="")
    check(
        "key_check_info",
        f"https://api.stackexchange.com/2.3/info?site=stackoverflow&key={escaped_key}",
    )
else:
    print("key_check_info: SKIPPED missing key")

if token:
    escaped_key = urllib.parse.quote(key, safe="")
    escaped_token = urllib.parse.quote(token, safe="")
    check(
        "token_check_me",
        "https://api.stackexchange.com/2.3/me"
        f"?site=stackoverflow&key={escaped_key}&access_token={escaped_token}",
    )
else:
    print("token_check_me: SKIPPED missing access token")
