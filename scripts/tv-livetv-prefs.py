"""Merge the stalker Live TV sources into Nuvio's nuvio_live_tv.xml SharedPreferences.

Reads the current XML on stdin (may be empty) and values from env, writes the new XML to stdout.
Exit 3 = nothing to change. Formats mirror LiveTvStorage.android.kt and LiveTvRepository.kt.
Run `python3 scripts/tv-livetv-prefs.py --self-test` to check it.
"""
import os
import re
import sys

FS, RS = "\x1f", "\x1e"  # field / record separators used by the app
PLAYLIST_ID = "stalker-m3u"


def xml_escape(s):
    # Android's serializer writes control chars as numeric refs; its parser reads them back.
    s = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace('"', "&quot;")
    return re.sub(r"[\x00-\x1f]", lambda m: f"&#{ord(m.group())};", s)


def esc_field(s):  # escapePlaylistField
    return s.replace("%", "%25").replace(RS, "%1E").replace(FS, "%1F")


def get(xml, key):
    m = re.search(rf'<string name="{re.escape(key)}">(.*?)</string>', xml, re.S)
    return xml_unescape(m.group(1)) if m else None


def xml_unescape(s):  # not html.unescape: it drops control-char refs like &#31;
    s = re.sub(r"&#(\d+);", lambda m: chr(int(m.group(1))), s)
    s = re.sub(r"&#x([0-9a-fA-F]+);", lambda m: chr(int(m.group(1), 16)), s)
    return s.replace("&quot;", '"').replace("&apos;", "'").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")


def put(xml, key, value):
    xml = re.sub(rf'\s*<string name="{re.escape(key)}">.*?</string>|\s*<string name="{re.escape(key)}" />', "", xml, flags=re.S)
    return xml.replace("</map>", f'    <string name="{key}">{xml_escape(value)}</string>\n</map>')


def merge(xml, env):
    if "</map>" not in xml:
        xml = "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n</map>\n"
    p = env["PROFILE"]
    changed = False

    def want(key, value):
        nonlocal xml, changed
        if get(xml, key) != value:
            xml, changed = put(xml, key, value), True

    if env.get("PORTAL") and env.get("MAC"):
        old = (get(xml, f"stalker_settings_{p}") or "").split(FS)
        enabled = old[4] if len(old) > 4 else "true"  # keep the user's on/off choice
        want(f"stalker_settings_{p}", FS.join([env["PORTAL"], env["MAC"].upper(), "", "", enabled]))
    if env.get("XT_URL"):
        old = (get(xml, f"xtream_settings_{p}") or "").split(FS)
        enabled = old[3] if len(old) > 3 else "true"
        want(f"xtream_settings_{p}", FS.join([env["XT_URL"], env.get("XT_USER", "test"), env.get("XT_PASS", "test"), enabled]))
    if env.get("M3U"):
        records = [r for r in (get(xml, f"playlists_blob_{p}") or "").split(RS) if r]
        ours = next((r for r in records if r.split(FS)[0] == PLAYLIST_ID), None)
        enabled = ours.split(FS)[4] if ours and len(ours.split(FS)) > 4 else "true"
        record = FS.join(esc_field(f) for f in [PLAYLIST_ID, "Stalker M3U", "Url", env["M3U"], enabled])
        merged = [record if r is ours else r for r in records] + ([record] if ours is None else [])
        want(f"playlists_blob_{p}", RS.join(merged))
    return xml, changed


def self_test():
    env = {"PROFILE": "1", "PORTAL": "http://h/stalker_portal/server/load.php", "MAC": "00:1a:79:aa:bb:cc",
           "M3U": "https://x/t/playlist.m3u?a=1&b=2", "XT_URL": "https://x/t", "XT_USER": "test", "XT_PASS": "test"}
    other = FS.join(["p1", "Mine", "Url", "https://other/list.m3u", "true"])
    start = "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n" \
            f'    <string name="playlists_blob_1">{xml_escape(other)}</string>\n' \
            f'    <string name="stalker_settings_1">{xml_escape(FS.join(["old", "MAC", "", "", "false"]))}</string>\n</map>\n'
    xml, changed = merge(start, env)
    assert changed
    assert get(xml, "stalker_settings_1") == FS.join([env["PORTAL"], "00:1A:79:AA:BB:CC", "", "", "false"])
    assert get(xml, "xtream_settings_1") == FS.join(["https://x/t", "test", "test", "true"])
    recs = get(xml, "playlists_blob_1").split(RS)
    assert recs[0] == other and recs[1].split(FS)[3] == env["M3U"], recs
    assert "&#31;" in xml and "&amp;b=2" in xml and "\x1f" not in xml
    assert merge(xml, env) == (xml, False)  # idempotent
    env["M3U"] = "https://x/new/playlist.m3u"
    xml2, changed = merge(xml, env)
    recs = get(xml2, "playlists_blob_1").split(RS)
    assert changed and len(recs) == 2 and recs[1].split(FS)[3] == env["M3U"]
    xml3, _ = merge("", env)
    assert xml3.startswith("<?xml") and get(xml3, "xtream_settings_1")
    print("self-test ok")


if __name__ == "__main__":
    if sys.argv[1:] == ["--self-test"]:
        self_test()
        sys.exit(0)
    out, changed = merge(sys.stdin.read(), os.environ)
    sys.stdout.write(out)
    sys.exit(0 if changed else 3)
