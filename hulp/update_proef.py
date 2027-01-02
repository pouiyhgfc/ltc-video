"""Speelt een update na op een nagebootste telefoon: oude app erop, nieuwe op een eigen servertje, en dan op de knoppen drukken.

Verwacht in de map PROEF: oud.apk, nieuw.apk (versie 9.1, zelfde sleutel), anders.apk (andere sleutel). Schermbeelden komen in PROEF/beeld.
Gebruik: python3 hulp/update_proef.py PROEF APP-ID RECHT, met als recht bijvoorbeeld android.permission.READ_MEDIA_VIDEO, alle-bestanden of geen.
"""
import functools, http.server, os, re, shutil, subprocess, sys, threading, time
from pathlib import Path

PROEF, APP, RECHT = Path(sys.argv[1]), sys.argv[2], sys.argv[3]
WEB, BEELD = PROEF / "web", PROEF / "beeld"
BESTAND = "LTC-Proef.apk"
vragen = []


def adb(*a, ok=True):
    return subprocess.run(["adb", *a], check=ok, capture_output=True, text=True).stdout


def sh(t, ok=True):
    return adb("shell", t, ok=ok)


class Server(http.server.SimpleHTTPRequestHandler):
    def do_GET(self):
        vragen.append(self.path)
        super().do_GET()

    def log_message(self, *a):
        pass


def zet_klaar(apk, code=91, versie="9.1", stuk=False):
    shutil.rmtree(WEB, ignore_errors=True)
    (WEB / "latest/download").mkdir(parents=True)
    (WEB / f"download/v{versie}").mkdir(parents=True)
    doel = WEB / f"download/v{versie}" / BESTAND
    shutil.copy(apk, doel)
    (PROEF / "nieuw.md").write_text("- Proef met updates\n- Nog een regel\n")
    maak = Path(__file__).with_name("maak_update_txt.py")
    tekst = subprocess.run([sys.executable, maak, doel, str(code), versie, PROEF / "nieuw.md"], check=True, capture_output=True, text=True).stdout
    (WEB / "latest/download/update.txt").write_text(tekst)
    if stuk:
        with open(doel, "r+b") as f:
            f.seek(1000)
            f.write(b"kapot")
    vragen.clear()


def scherm():
    for _ in range(5):
        if "dumped" in sh("uiautomator dump /sdcard/s.xml", ok=False):
            x = sh("cat /sdcard/s.xml")
            if "isn&apos;t responding" not in x and "isn't responding" not in x:
                return x
            l, b, r, o = vind("Wait", x)  # de telefoon zelf is traag, niet de app
            sh(f"input tap {(l + r) // 2} {(b + o) // 2}")
        time.sleep(1)
    return ""


def vind(patroon, x):
    for knoop in re.findall(r"<node [^>]*>", x):
        if 'enabled="false"' not in knoop and re.search(rf'(?:text|content-desc)="(?:{patroon})"', knoop):
            return [int(n) for n in re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', knoop).groups()]


def foto(naam):
    with open(BEELD / f"{naam}.png", "wb") as f:
        f.write(subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True).stdout)


def wacht(patroon, seconden=40):
    eind = time.time() + seconden
    while time.time() < eind:
        x = scherm()
        if p := vind(patroon, x):
            return p
        time.sleep(1)
    vast(f"NIET GEVONDEN: {patroon}\nOp het scherm: {re.findall(r'text=.([^<>]+?). resource', x)}")


def vast(waarom):
    foto("vast")
    print("gevraagd:", vragen, flush=True)
    print(sh(f"logcat -d -s ActivityManager:I ActivityTaskManager:I ConnectivityService:I | grep -E '{APP}|CONNECTED|VALIDATED' | tail -25", ok=False), flush=True)
    adb("root", ok=False)
    time.sleep(3)
    print("opgeslagen:", sh(f"cat /data/data/{APP}/shared_prefs/updates.xml; date +%s", ok=False), flush=True)
    sys.exit(waarom)


def tik(patroon, **k):
    l, b, r, o = wacht(patroon, **k)
    sh(f"input tap {(l + r) // 2} {(b + o) // 2}")
    time.sleep(1)


def start():
    sh(f"am force-stop {APP}")
    sh(f"monkey -p {APP} -c android.intent.category.LAUNCHER 1")
    time.sleep(3)


def wacht_op_kijken():
    """Tot de app heeft gekeken, en nog even of hij het niet vaker doet."""
    eind = time.time() + 30
    while not vragen and time.time() < eind:
        time.sleep(0.5)
    time.sleep(3)
    return vragen.count("/latest/download/update.txt")


def schoon(met_recht=True):
    """Alsof hij net is geïnstalleerd, en één keer geopend."""
    sh(f"pm clear {APP}")
    if met_recht:
        geef_recht()
    elif RECHT == "alle-bestanden":
        sh(f"appops set --uid {APP} MANAGE_EXTERNAL_STORAGE default")
    time.sleep(3)  # Android sluit de app na het wissen soms nog een keer af
    vragen.clear()
    start()
    if (n := wacht_op_kijken()) != 1:
        vast(f"{n} keer gekeken bij de eerste keer openen, verwacht 1")


def naar_updates():
    tik("Settings")
    for _ in range(6):
        if vind("Check for updates", scherm()):
            break
        time.sleep(1)


def code():
    return int(re.search(r"versionCode=(\d+)", sh(f"dumpsys package {APP}"))[1])


def versienaam():
    return re.search(r"versionName=(\S+)", sh(f"dumpsys package {APP}"))[1]


def zeg(goed, wat):
    print(("GOED  " if goed else "FOUT  ") + wat, flush=True)
    if not goed:
        foto("fout")
        sys.exit(1)


def geef_recht():
    if RECHT == "alle-bestanden":
        sh(f"appops set --uid {APP} MANAGE_EXTERNAL_STORAGE allow")
    elif RECHT != "geen":
        sh(f"pm grant {APP} {RECHT}")


def heeft_recht():
    if RECHT == "alle-bestanden":
        return "allow" in sh(f"appops get {APP} MANAGE_EXTERNAL_STORAGE")
    return RECHT == "geen" or "granted=true" in re.search(rf"{RECHT}: .*", sh(f"dumpsys package {APP}"))[0]


def verse_app():
    adb("uninstall", APP, ok=False)
    adb("install", str(PROEF / "oud.apk"))
    geef_recht()


def main():
    BEELD.mkdir(exist_ok=True)
    WEB.mkdir(exist_ok=True)
    srv = http.server.ThreadingHTTPServer(("0.0.0.0", 8123), functools.partial(Server, directory=str(WEB)))
    threading.Thread(target=srv.serve_forever, daemon=True).start()
    sh("settings put global package_verifier_user_consent -1", ok=False)
    sh("settings put global hide_error_dialogs 1", ok=False)

    for _ in range(60):  # vlak na het opstarten heeft de telefoon nog geen netwerk
        if "1 received" in sh("ping -c 1 -W 1 10.0.2.2", ok=False):
            break
        time.sleep(1)
    else:
        sys.exit("De nagebootste telefoon krijgt geen netwerk")

    print("1. Geen update", flush=True)
    zet_klaar(PROEF / "oud.apk", code=1, versie="1.0")
    verse_app()
    oud = code()
    start()
    if (n := wacht_op_kijken()) != 1:
        vast(f"{n} keer gekeken bij de eerste keer openen, verwacht 1")
    zeg(True, "precies één keer gekeken")
    zeg(vind("Version .* is ready", scherm()) is None, "geen regel als er niets nieuws is")
    start()
    zeg(len(vragen) == 1, "bij opnieuw openen niet nog eens")
    naar_updates()
    foto("1-instellingen")
    zeg(vind(re.escape(f"Version {versienaam()}"), scherm()), "de versie staat in de instellingen")
    tik("Check for updates")
    wacht("You're up to date. Checked today .*|You&apos;re up to date. Checked today .*")
    zeg(True, "de knop zegt dat je bij bent")
    foto("2-bij")

    print("2. Kapotte download", flush=True)
    zet_klaar(PROEF / "nieuw.apk", stuk=True)
    tik("Check for updates")
    wacht("Version 9.1 is ready to install")
    foto("2b-klaar")
    zeg(vind("Check for updates", scherm()), "de checkknop blijft staan als er een update is")
    tik("Update to 9.1")
    wacht("Update")
    foto("3-blad")
    tik("Update")
    wacht("The download didn't work. Nothing changed.")
    zeg(code() == oud, "kapotte download wordt niet geïnstalleerd")

    print("3. Andere sleutel", flush=True)
    zet_klaar(PROEF / "anders.apk")
    # de som die de app kent hoort bij het vorige bestand: hij kijkt na de fout zelf opnieuw, en dan klopt het wel
    tik("Update")
    wacht("The download didn't work. Nothing changed.")
    time.sleep(2)
    tik("Update")
    wacht("This update isn't from the maker.*")
    foto("4-andere-sleutel")
    zeg(code() == oud, "app met een andere sleutel wordt geweigerd")

    print("4. Later en uitzetten", flush=True)
    tik("Later")
    start()
    zeg(vind("Version 9.1 is ready", scherm()) is None, "na Later vandaag geen regel meer")

    print("4b. Uitgave ingetrokken", flush=True)
    zet_klaar(PROEF / "oud.apk", code=1, versie="1.0")
    shutil.rmtree(WEB / "download")
    naar_updates()
    tik("Update to 9.1")
    tik("Update")
    wacht("That update was withdrawn.*")
    zeg(True, "een ingetrokken uitgave verdwijnt vanzelf")

    if RECHT != "geen":
        print("4c. Zonder toegang", flush=True)
        zet_klaar(PROEF / "nieuw.apk")
        schoon(met_recht=False)
        start()
        wacht("Allow access")
        wacht("Version 9.1 is ready")
        foto("4c-zonder-toegang")
        zeg(True, "ook zonder toegang zie je de update")

    print("5. Echte update", flush=True)
    zet_klaar(PROEF / "nieuw.apk")
    for keer in range(5):  # een nieuwe app vindt hem altijd, en laat hem pas bij de volgende keer openen zien
        schoon()
        zeg(vind("Version 9.1 is ready", scherm()) is None, f"verschijnt niet terwijl je bezig bent ({keer + 1})")
        start()
        wacht("Version 9.1 is ready")
    foto("5-regel")
    tik("Version 9.1 is ready")
    tik("Update")
    # Android vraagt één keer of deze app apps mag installeren
    wacht(".*allowed to install unknown apps.*")
    foto("6-android-vraagt")
    aantal = len(vragen)
    tik("Settings")
    tik("Allow from this source")
    sh("input keyevent BACK")
    time.sleep(3)
    print("Na het toestaan:", re.findall(r'text="([^"]+)"', scherm())[:6], flush=True)
    start()
    tik("Version 9.1 is ready")
    tik("Update")
    wacht("Cancel")
    zeg(len(vragen) == aantal, "al gedownload: niet nog een keer")
    foto("7-android-installeert")
    tik("Update|Install")
    eind = time.time() + 60
    while code() == oud and time.time() < eind:
        time.sleep(2)
    zeg(code() == 91, "de nieuwe versie staat erop")
    time.sleep(2)
    foto("8-klaar")
    print("Op het scherm na afloop:", re.findall(r'text="([^"]+)"', scherm()))
    start()
    time.sleep(2)
    zeg(vind("Version .* is ready", scherm()) is None, "daarna is de regel weg")
    zeg(heeft_recht(), "rechten zijn gebleven")
    foto("9-nieuw")
    print("ALLES GOED")


if __name__ == "__main__":
    main()
