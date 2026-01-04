# 📦 Kölcsönző Rendszer (Rental System)

Egy kicsi, Java alapú asztali alkalmazás, amelyet eszközök kölcsönzésének és készletkezelésének adminisztrációjára terveztek. A projekt **JavaFX** grafikus felületet és **SQLite** adatbázist használ, biztosítva a könnyű hordozhatóságot és a megbízható adattárolást.

## 🚀 Funkciók

A rendszer három fő modulból áll, teljes körű CRUD (Létrehozás, Olvasás, Frissítés, Törlés) funkcionalitással:

### 🛠️ 1. Eszközök Kezelése (Inventory)
- Új eszközök felvétele (Megnevezés, Leírás, Teljes mennyiség).
- **Készletfigyelés:** A rendszer automatikusan számolja az elérhető mennyiséget a kölcsönzések alapján.
- Szerkesztés és Törlés (Védelmi mechanizmus: nem törölhető olyan eszköz, amiből van kiadva példány).

### 👥 2. Ügyfelek Kezelése (Clients)
- Ügyfelek nyilvántartása (Név, Elérhetőség).
- Szerkesztés és Törlés (Védelmi mechanizmus: nem törölhető olyan ügyfél, akinek van aktív tartozása).

### 🤝 3. Kölcsönzések (Rentals)
- **Tranzakcionális működés:** A kölcsönzés rögzítése és a készlet csökkentése atomi műveletként történik.
- **Validáció:** Nem enged negatív készletet vagy nem létező mennyiség kölcsönzését.
- **Visszavétel:** A kölcsönzés lezárásakor (törléskor) a készlet automatikusan visszakerül a raktárba.
- Átlátható táblázatos nézet nevesített adatokkal (JOIN lekérdezések).

---

## 💻 Technológiák

- **Nyelv:** Java 17+
- **UI Keretrendszer:** JavaFX (Programmatic Layout)
- **Adatbázis:** SQLite (JDBC)
- **Build Tool:** Maven
- **Csomagolás:** `jpackage` (Self-contained application)
