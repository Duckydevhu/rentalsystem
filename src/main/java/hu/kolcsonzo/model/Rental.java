package hu.kolcsonzo.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Rental {
    private int id;
    private int itemId;     // Melyik tárgy? (Csak az ID-t tároljuk!)
    private int personId;   // Kicsoda? (Csak az ID-t tároljuk!)
    private int amount;     // Mennyit vitt el?
    private LocalDateTime rentDate; // Mikor?

    private String itemName;
    private String personName;

    // Formázó a dátum kiírásához (pl. 2023-10-25 14:30)
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public Rental(int itemId, int personId, int amount) {
        this.itemId = itemId;
        this.personId = personId;
        this.amount = amount;
        this.rentDate = LocalDateTime.now(); // Létrehozáskor az aktuális idő
    }

    // Konstruktor adatbázisból való betöltéshez (amikor a dátum már stringként jön)
    public Rental(int id, int itemId, int personId, int amount, String dateString) {
        this.id = id;
        this.itemId = itemId;
        this.personId = personId;
        this.amount = amount;
        this.rentDate = LocalDateTime.parse(dateString); // String -> LocalDateTime konverzió
    }

    public int getItemId() { return itemId; }
    public int getPersonId() { return personId; }
    public int getAmount() { return amount; }
    public String getFormattedDate() { return rentDate.format(formatter); }
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getPersonName() { return personName; }
    public void setPersonName(String personName) { this.personName = personName; }

    // Fontos: Az adatbázisnak String formátumban adjuk vissza a mentéshez
    public String getIsoDate() { return rentDate.toString(); }

    @Override
    public String toString() {
        return String.format("Kölcsönzés [TárgyID: %d | SzemélyID: %d | Db: %d | Dátum: %s]",
                itemId, personId, amount, getFormattedDate());
    }
}