"""Maakt update.txt bij een app: dit leest de app om te zien of er iets nieuws is (zie deel/.../Uitgave.kt).

Gebruik: python3 maak_update_txt.py APK CODE VERSIE [BESTAND MET WAT ER NIEUW IS] > update.txt
"""
import hashlib, sys
from pathlib import Path

apk, code, versie = Path(sys.argv[1]), int(sys.argv[2]), sys.argv[3]
data = apk.read_bytes()
nieuw = Path(sys.argv[4]).read_text(encoding="utf-8").strip() if len(sys.argv) > 4 else ""
print(f"code={code}\nversie={versie}\nbestand={apk.name}\ngrootte={len(data)}\nsha256={hashlib.sha256(data).hexdigest()}\n\n{nieuw}")
