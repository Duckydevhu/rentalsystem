package hu.kolcsonzo.model;

/**
 * A kölcsönözhető tételeket reprezentáló osztály.
 * POJO (Plain Old Java Object) elveket követ.
 */
public class Item {

    // 1. Mezők (Fields) - Privát láthatóság a "Data Hiding" (tokozás) miatt
    private int id;                 // Egyedi azonosító (adatbázishoz)
    private String name;            // Megnevezés (pl. "Ütvefúró")
    private String description;     // Leírás
    private int totalQuantity;      // Összesen hány darabunk van
    private int rentedQuantity;     // Jelenleg mennyi van kiadva

    // 2. Konstruktor (Constructor) - Az objektum létrehozásakor fut le
    public Item(String name, String description, int totalQuantity) {
        this.name = name;
        this.description = description;
        // Kezdetben 0 van kiadva, és a total nem lehet negatív
        this.totalQuantity = Math.max(0, totalQuantity);
        this.rentedQuantity = 0;
    }

    // 3. Üzleti logika (Business Logic) - Itt valósítjuk meg a szabályokat

    /**
     * Kiszámolja, hány darab érhető el éppen.
     * @return Elérhető darabszám
     */
    public int getAvailableQuantity() {
        return totalQuantity - rentedQuantity;
    }

    /**
     * Megpróbál kikölcsönözni egy adott mennyiséget.
     * @param amount A kért darabszám
     * @return true, ha sikerült (volt elég), false, ha nem.
     */
    public boolean rent(int amount) {
        if (amount <= 0) {
            System.out.println("Hiba: Csak pozitív mennyiséget lehet kölcsönözni.");
            return false;
        }

        if (amount > getAvailableQuantity()) {
            System.out.println("Hiba: Nincs elég készlet! (Kért: " + amount + ", Elérhető: " + getAvailableQuantity() + ")");
            return false;
        }

        // Ha minden rendben, növeljük a kiadott mennyiséget
        this.rentedQuantity += amount;
        return true;
    }

    /**
     * Visszavesz egy adott mennyiséget (visszahozzák a tárgyat).
     */
    public void returnItem(int amount) {
        if (amount <= 0) return;

        // Nem hozhatnak vissza többet, mint amennyi kint van
        if (this.rentedQuantity - amount < 0) {
            System.out.println("Hiba: Többet hoztak vissza, mint amennyi ki volt adva?");
            this.rentedQuantity = 0; // Helyreállítjuk 0-ra
        } else {
            this.rentedQuantity -= amount;
        }
    }

    // 4. Getters és Setters - Hogy más osztályok is elérjék az adatokat
    // (A modern Java fejlesztésben gyakran használnak Lombokot ennek elkerülésére, de most kiírjuk a tanulás kedvéért)

    public String getName() { return name; }
    public void setId(int id) { this.id = id; }
    public int getId() {
        return id;
    }
    public void setName(String name) { this.name = name; }
    public int getRentedQuantity() {
        return rentedQuantity;
    }
    public void setDescription(String description) {
        this.description = description;
    }

    public int getTotalQuantity() { return totalQuantity; }
    // Itt is figyelhetünk, hogy ne lehessen a jelenleg kiadott alá csökkenteni a készletet
    public void setTotalQuantity(int totalQuantity) {
        if (totalQuantity >= rentedQuantity) {
            this.totalQuantity = totalQuantity;
        } else {
            System.out.println("Hiba: Nem csökkentheted a készletet a már kiadott mennyiség alá!");
        }
    }

    // Override: Felülírjuk az alapértelmezett szöveges megjelenítést
    @Override
    public String toString() {
        return String.format("Tétel: %s | Összes: %d | Kiadva: %d | Elérhető: %d",
                name, totalQuantity, rentedQuantity, getAvailableQuantity());
    }

    // Item.java bővítése

    public String getDescription() { return description; }

    // Ezt csak az adatbázis betöltésénél használjuk óvatosan!
    public void setRentedQuantity(int rentedQuantity) {
        this.rentedQuantity = rentedQuantity;
    }

}