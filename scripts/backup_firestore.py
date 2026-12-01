"""
Fidanlik Cloud Firestore Ucretsiz JSON Yedekleme Betigi (Gun 5 - Veritabani Yedegi)

Firestore'un yonetilen export ozelligi Blaze (faturalandirmali) plan istedigi icin
Spark (ucretsiz) planda tum koleksiyonlari ve carts/{uid}/items alt koleksiyonunu
yerel bir JSON dosyasina aktarir.

Kullanim:
1) Firebase Console -> Project Settings -> Service Accounts -> Generate new private key
   ile indirdiginiz dosyayi `serviceAccountKey.json` adiyla proje kokune koyun
   (Bu dosya .gitignore icindedir, GitHub'a yuklenmez!).
2) Paket kurulumu:
   pip install firebase-admin
3) Calistirma:
   python scripts/backup_firestore.py
"""

from datetime import datetime, timezone
import json
from pathlib import Path
import sys

import firebase_admin
from firebase_admin import credentials, firestore


ROOT_DIR = Path(__file__).resolve().parent.parent
KEY_PATH = ROOT_DIR / "serviceAccountKey.json"
BACKUP_DIR = ROOT_DIR / "backups"
TOP_COLLECTIONS = ("users", "products", "orders")


def serialize_value(value):
    """Firestore tiplerini (Timestamp, DocumentReference vb.) JSON uyumlu hale getirir."""
    if hasattr(value, "isoformat"):
        return value.isoformat()
    if hasattr(value, "path"):
        return value.path
    if isinstance(value, dict):
        return {k: serialize_value(v) for k, v in value.items()}
    if isinstance(value, list):
        return [serialize_value(v) for v in value]
    return value


def export_firestore():
    if not KEY_PATH.exists():
        print(f"Hata: {KEY_PATH} bulunamadi.")
        print("Firebase Console -> Project Settings -> Service Accounts -> Generate new private key")
        print("ile anahtari indirip proje kokune 'serviceAccountKey.json' adiyla kaydedin.")
        sys.exit(1)

    cred = credentials.Certificate(str(KEY_PATH))
    firebase_admin.initialize_app(cred)
    db = firestore.client()

    data = {
        "exportedAt": datetime.now(timezone.utc).isoformat(),
        "collections": {},
        "carts": {},
    }

    for name in TOP_COLLECTIONS:
        docs = {}
        for doc in db.collection(name).stream():
            docs[doc.id] = serialize_value(doc.to_dict())
        data["collections"][name] = docs
        print(f"Disa aktarildi: {name} ({len(docs)} kayit)")

    # Sepetler carts/{uid}/items alt koleksiyonunda tutulur
    cart_count = 0
    for cart_doc in db.collection("carts").list_documents():
        items = {}
        for item_doc in cart_doc.collection("items").stream():
            items[item_doc.id] = serialize_value(item_doc.to_dict())
        if items:
            data["carts"][cart_doc.id] = items
            cart_count += 1
    print(f"Disa aktarildi: carts ({cart_count} kullanici sepeti)")

    BACKUP_DIR.mkdir(parents=True, exist_ok=True)
    stamp = datetime.now().strftime("%Y%m%d_%H%M%S")
    out_path = BACKUP_DIR / f"firestore_backup_{stamp}.json"
    out_path.write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"Yedek tamamlandi: {out_path}")


if __name__ == "__main__":
    export_firestore()
