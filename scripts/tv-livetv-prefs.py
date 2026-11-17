"""Merge the stalker Live TV sources into Nuvio's Live TV settings store.

Reads the current store on stdin (may be empty) and values from env, writes the new store to stdout.
Default format: Android's nuvio_live_tv.xml SharedPreferences. With --properties: the desktop app's
nuvio_live_tv.properties (java.util.Properties, written by DesktopStorage). Same keys and values in both.
Exit 3 = nothing to change. Formats mirror LiveTvStorage.android.kt / .desktop.kt and LiveTvRepository.kt.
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


def props_load(text):
    """java.util.Properties.load subset: key=value lines, # comments, backslash escapes incl. \\uXXXX."""
    out = {}
    for line in text.splitlines():
        if not line.strip() or line.lstrip()[0] in "#!":
            continue
        m = re.match(r"((?:\\.|[^=:\\])*)[=:](.*)", line)  # DesktopStorage never writes continuation lines
        if m:
            out[props_unescape(m.group(1).strip())] = props_unescape(m.group(2))
    return out


def props_unescape(s):
    s = re.sub(r"\\u([0-9a-fA-F]{4})", lambda m: chr(int(m.group(1), 16)), s)
    return re.sub(r"\\(.)", lambda m: {"t": "\t", "n": "\n", "r": "\r", "f": "\f"}.get(m.group(1), m.group(1)), s)


def props_escape(s, key=False):
    s = s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "\\r").replace("\f", "\\f")
    s = re.sub(r"([=:#!])", r"\\\1", s)
    if key:
        s = s.replace(" ", "\\ ")
    s = re.sub(r"^ ", r"\\ ", s)
    return re.sub(r"[^\x20-\x7e]", lambda m: f"\\u{ord(m.group()):04X}", s)


def props_store(d):
    return "#Nuvio desktop preferences\n" + "".join(f"{props_escape(k, True)}={props_escape(v)}\n" for k, v in d.items())


def merge_properties(text, env):
    d = props_load(text)
    store = {"get": d.get, "put": lambda k, v: d.__setitem__(k, v)}
    changed = merge_into(store, env)
    return props_store(d), changed


def merge(xml, env):
    if "</map>" not in xml:
        xml = "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>\n<map>\n</map>\n"
    box = [xml]

    def put_xml(key, value):
        box[0] = put(box[0], key, value)

    changed = merge_into({"get": lambda k: get(box[0], k), "put": put_xml}, env)
    return box[0], changed


def merge_into(store, env):
    p = env["PROFILE"]
    changed = False

    def want(key, value):
        nonlocal changed
        if store["get"](key) != value:
            store["put"](key, value)
            changed = True

    read = store["get"]
    if env.get("PORTAL") and env.get("MAC"):
        old = (read(f"stalker_settings_{p}") or "").split(FS)
        enabled = old[4] if len(old) > 4 else "true"  # keep the user's on/off choice
        want(f"stalker_settings_{p}", FS.join([env["PORTAL"], env["MAC"].upper(), "", "", enabled]))
    if env.get("XT_URL"):
        old = (read(f"xtream_settings_{p}") or "").split(FS)
        enabled = old[3] if len(old) > 3 else "true"
        want(f"xtream_settings_{p}", FS.join([env["XT_URL"], env.get("XT_USER", "test"), env.get("XT_PASS", "test"), enabled]))
    if env.get("M3U"):
        records = [r for r in (read(f"playlists_blob_{p}") or "").split(RS) if r]
        ours = next((r for r in records if r.split(FS)[0] == PLAYLIST_ID), None)
        enabled = ours.split(FS)[4] if ours and len(ours.split(FS)) > 4 else "true"
        record = FS.join(esc_field(f) for f in [PLAYLIST_ID, "Stalker M3U", "Url", env["M3U"], enabled])
        merged = [record if r is ours else r for r in records] + ([record] if ours is None else [])
        want(f"playlists_blob_{p}", RS.join(merged))
    return changed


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
    # Desktop .properties: other keys survive, control chars become \uXXXX, round-trips and is idempotent.
    props_in = "#Nuvio desktop preferences\n#Mon Nov 17\nchannel_view_mode_1=Grid\nweird\\:key=a\\=b\n"
    out, changed = merge_properties(props_in, env)
    d = props_load(out)
    assert changed and d["channel_view_mode_1"] == "Grid" and d["weird:key"] == "a=b", d
    assert d["stalker_settings_1"].split(FS)[1] == "00:1A:79:AA:BB:CC" and "\\u001F" in out and "\x1f" not in out
    assert d["playlists_blob_1"].split(FS)[3] == env["M3U"]
    assert merge_properties(out, env) == (out, False)
    print("self-test ok")


if __name__ == "__main__":
    if sys.argv[1:] == ["--self-test"]:
        self_test()
        sys.exit(0)
    fn = merge_properties if sys.argv[1:] == ["--properties"] else merge
    out, changed = fn(sys.stdin.read(), os.environ)
    sys.stdout.write(out)
    sys.exit(0 if changed else 3)
