import os, json, base64, pathlib
raw = os.environ.get("MEIWORKOUT_SIGNING_JSON", "")
if not raw:
    raise SystemExit("Missing MEIWORKOUT_SIGNING_JSON; no signed release produced.")
payload = json.loads(raw)
if payload.get("alias") != "meiworkout":
    raise SystemExit("Unexpected signing alias")
password = payload["password"]
key = base64.b64decode(payload["keystore"], validate=True)
if not key or not isinstance(password, str) or not password.strip():
    raise SystemExit("Incomplete signing secret")
print("::add-mask::" + password)
directory = pathlib.Path(".signing")
directory.mkdir(mode=0o700, exist_ok=True)
for name, data in (("keystore.p12", key), ("password", password.encode())):
    path = directory / name
    path.write_bytes(data)
    path.chmod(0o600)
