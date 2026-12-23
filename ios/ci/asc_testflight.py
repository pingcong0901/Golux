#!/usr/bin/env python3
"""App Store Connect: set up TestFlight internal testing for Golux (stdlib only).

- Creates the internal beta group "Golux 内部测试" (access to all builds) if missing.
- Adds every App Store Connect user of the team to that group as a tester.
- Waits for the newest build to finish processing and reports its state.

Env: ASC_KEY_ID, ASC_ISSUER_ID, ASC_KEY_PATH (.p8 file), BUNDLE_ID.
Personal data (names, emails) is never printed; only counts.
"""
import base64, json, os, subprocess, sys, tempfile, time, urllib.error, urllib.request

API = "https://api.appstoreconnect.apple.com/v1"
GROUP_NAME = "Golux 内部测试"


def b64url(b: bytes) -> str:
    return base64.urlsafe_b64encode(b).rstrip(b"=").decode()


def der_to_raw(sig: bytes) -> bytes:
    # ECDSA DER: 30 len 02 rlen r 02 slen s  ->  r||s (32 bytes each)
    assert sig[0] == 0x30
    i = 2 if sig[1] < 0x80 else 2 + (sig[1] & 0x7F)
    out = b""
    for _ in range(2):
        assert sig[i] == 0x02
        n = sig[i + 1]
        v = sig[i + 2:i + 2 + n].lstrip(b"\x00")
        out += v.rjust(32, b"\x00")
        i += 2 + n
    return out


def token() -> str:
    header = {"alg": "ES256", "kid": os.environ["ASC_KEY_ID"], "typ": "JWT"}
    now = int(time.time())
    payload = {"iss": os.environ["ASC_ISSUER_ID"], "iat": now, "exp": now + 1100, "aud": "appstoreconnect-v1"}
    signing_input = f"{b64url(json.dumps(header).encode())}.{b64url(json.dumps(payload).encode())}".encode()
    with tempfile.NamedTemporaryFile() as f:
        f.write(signing_input)
        f.flush()
        der = subprocess.run(["openssl", "dgst", "-sha256", "-sign", os.environ["ASC_KEY_PATH"], f.name],
                             check=True, capture_output=True).stdout
    return f"{signing_input.decode()}.{b64url(der_to_raw(der))}"


_tok = {"v": None, "t": 0}


def call(method, path, body=None, ok=(200, 201, 204)):
    if not _tok["v"] or time.time() - _tok["t"] > 900:
        _tok["v"], _tok["t"] = token(), time.time()
    url = path if path.startswith("http") else API + path
    req = urllib.request.Request(url, method=method, data=json.dumps(body).encode() if body else None,
                                 headers={"Authorization": f"Bearer {_tok['v']}", "Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(req, timeout=60) as r:
            raw = r.read()
            return r.status, (json.loads(raw) if raw else {})
    except urllib.error.HTTPError as e:
        raw = e.read()
        data = json.loads(raw) if raw else {}
        if e.code in ok:
            return e.code, data
        return e.code, data


def must(status, data, what):
    if status >= 300:
        errs = [f"{x.get('status')} {x.get('code')}: {x.get('detail')}" for x in data.get("errors", [])]
        print(f"::error::{what} 失败 ({status}) {'; '.join(errs)}")
        sys.exit(1)
    return data


def main():
    bundle = os.environ.get("BUNDLE_ID", "com.golux.app")
    apps = must(*call("GET", f"/apps?filter[bundleId]={bundle}"), "查找 App")["data"]
    if not apps:
        print(f"::error::App Store Connect 里没有 Bundle ID 为 {bundle} 的 App")
        sys.exit(1)
    app_id = apps[0]["id"]
    print(f"App: {apps[0]['attributes'].get('name')} ({bundle})")

    groups = must(*call("GET", f"/apps/{app_id}/betaGroups?limit=200"), "读取测试组")["data"]
    group = next((g for g in groups if g["attributes"].get("isInternalGroup") and g["attributes"]["name"] == GROUP_NAME), None)
    if group is None:
        group = must(*call("POST", "/betaGroups", {"data": {
            "type": "betaGroups",
            "attributes": {"name": GROUP_NAME, "isInternalGroup": True, "hasAccessToAllBuilds": True},
            "relationships": {"app": {"data": {"type": "apps", "id": app_id}}}}}), "创建内部测试组")["data"]
        print(f"已创建内部测试组「{GROUP_NAME}」（自动获得所有新 build）")
    else:
        print(f"内部测试组「{GROUP_NAME}」已存在")
    gid = group["id"]

    users = must(*call("GET", "/users?limit=200"), "读取团队成员")["data"]
    existing = must(*call("GET", f"/betaGroups/{gid}/betaTesters?limit=200"), "读取测试员")["data"]
    have = {t["attributes"].get("email", "").lower() for t in existing}
    added = failed = 0
    for u in users:
        a = u["attributes"]
        email = (a.get("username") or a.get("email") or "").lower()
        if not email or email in have:
            continue
        st, data = call("POST", "/betaTesters", {"data": {
            "type": "betaTesters",
            "attributes": {"email": email, "firstName": a.get("firstName") or "Golux", "lastName": a.get("lastName") or "Tester"},
            "relationships": {"betaGroups": {"data": [{"type": "betaGroups", "id": gid}]}}}})
        if st < 300 or st == 409:
            added += 1
        else:
            failed += 1
            codes = ",".join(str(x.get("code")) for x in data.get("errors", []))
            print(f"::warning::有 1 位成员加入测试组失败（{st} {codes}）")
    print(f"团队成员 {len(users)} 人；本次新加入测试组 {added} 人；原有 {len(existing)} 人；失败 {failed} 人")

    deadline = time.time() + int(os.environ.get("WAIT_MINUTES", "40")) * 60
    while True:
        builds = must(*call("GET", f"/builds?filter[app]={app_id}&sort=-uploadedDate&limit=1"), "读取 build")["data"]
        if not builds:
            print("还没有 build")
            break
        b = builds[0]["attributes"]
        state = b.get("processingState")
        print(f"最新 build {b.get('version')}：{state}")
        if state != "PROCESSING" or time.time() > deadline:
            break
        time.sleep(60)
    if state == "VALID":
        bid = builds[0]["id"]
        # Internal group has access to all builds; add explicitly as well (harmless if already there).
        call("POST", f"/betaGroups/{gid}/relationships/builds", {"data": [{"type": "builds", "id": bid}]}, ok=(204, 409, 422))
        summary = f"build {b.get('version')} 已处理完成，内部测试组「{GROUP_NAME}」可以在 TestFlight App 里安装。"
    else:
        summary = f"build {b.get('version') if builds else '-'} 状态：{state}"
    print(summary)
    if os.environ.get("GITHUB_STEP_SUMMARY"):
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a") as f:
            f.write(f"### TestFlight 内部测试\n{summary}\n")


if __name__ == "__main__":
    main()
