"""Cleans up channels.json and bundles the channel logos with the app.

Usage (from the project root):
    pip install pillow
    python tools/update_channels.py

- Channels whose stream is not https are removed, and http backup links are dropped,
  because the app only allows encrypted connections.
- Every logo that is still a web link is downloaded once, resized and saved in
  composeResources/files/logos. Its logoUrl becomes "logos/<file>", so the app never
  contacts logo servers. Logos that can't be downloaded are removed (the app shows a TV icon).
- Logo files no channel uses any more are deleted.
"""
import io
import json
import pathlib
import re
import urllib.request

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
FILES = ROOT / "composeApp" / "src" / "commonMain" / "composeResources" / "files"
CHANNELS = FILES / "channels.json"
LOGOS = FILES / "logos"
MAX_SIZE = (256, 256)
USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/147.0 Safari/537.36"


def logo_file_name(channel_id):
    return re.sub(r"[^a-z0-9.]+", "_", channel_id.lower()).strip("_") + ".webp"


def download_logo(url, target):
    request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    with urllib.request.urlopen(request, timeout=30) as response:
        image = Image.open(io.BytesIO(response.read()))
        image.load()
    image = image.convert("RGBA")
    image.thumbnail(MAX_SIZE, Image.LANCZOS)
    image.save(target, "WEBP", quality=90, method=6)


data = json.loads(CHANNELS.read_text(encoding="utf-8"))
LOGOS.mkdir(parents=True, exist_ok=True)

kept, removed, failed_logos = [], [], []
for channel in data["channels"]:
    if not channel.get("streamUrl", "").startswith("https://"):
        removed.append(channel["name"])
        continue
    if not channel.get("backupUrl", "").startswith("https://"):
        channel.pop("backupUrl", None)

    logo = channel.get("logoUrl", "")
    if logo.startswith("https://"):
        name = logo_file_name(channel["id"])
        try:
            download_logo(logo, LOGOS / name)
            channel["logoUrl"] = f"logos/{name}"
        except Exception as error:  # noqa: BLE001 - any failure just means no logo
            failed_logos.append(f"{channel['name']} ({error})")
            channel.pop("logoUrl", None)
    elif logo.startswith("logos/"):
        if not (FILES / logo).exists():
            failed_logos.append(f"{channel['name']} (missing {logo})")
            channel.pop("logoUrl", None)
    elif logo:
        channel.pop("logoUrl", None)
    kept.append(channel)

used = {channel["logoUrl"].removeprefix("logos/") for channel in kept if "logoUrl" in channel}
for file in LOGOS.iterdir():
    if file.name not in used:
        file.unlink()

data["channels"] = kept
CHANNELS.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

print(f"{len(kept)} channels kept, {len(used)} logos bundled")
if removed:
    print("Removed (not https):", ", ".join(removed))
if failed_logos:
    print("No logo:", "; ".join(failed_logos))
