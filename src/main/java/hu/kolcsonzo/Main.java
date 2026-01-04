package hu.kolcsonzo;

import hu.kolcsonzo.database.DatabaseHandler;
import hu.kolcsonzo.model.Item;
import hu.kolcsonzo.model.Person;

public class Main {
    public static void main(String[] args) {
        DatabaseHandler dbHandler = new DatabaseHandler();
        dbHandler.createNewTable();

        System.out.println("--- ADATOK ELŐKÉSZÍTÉSE ---");

        // 1. Tétel
        Item drill = new Item("Ütvefúró", "Bosch", 10);
        if (!dbHandler.itemExists(drill.getName())) {
            dbHandler.insertItem(drill);
        }

        // 2. Személy
        Person person = new Person("Kovács János", "janos@email.com");
        if (!dbHandler.personExists(person.getName())) {
            dbHandler.insertPerson(person);
        }

        System.out.println("--- KÖLCSÖNZÉS FOLYAMATA ---");

        // A valóságban itt lekérdeznénk az ID-t a névből, de most egyszerűsítünk:
        // Tudjuk, hogy mivel most hoztuk létre őket (vagy elsők voltak),
        // az Item ID = 1 és Person ID = 1 (ha üres DB-vel indultál).
        // Ha nem vagy biztos benne, töröld a rental.db fájlt futtatás előtt!

        int itemToRentId = 1;
        int personWhoRentsId = 1;
        int amountToRent = 2;

        System.out.println("Kölcsönzési kísérlet: 2 db Ütvefúró -> Kovács Jánosnak...");

        boolean success = dbHandler.rentItem(itemToRentId, personWhoRentsId, amountToRent);

        if (success) {
            System.out.println("SIKER! A tétel kiadva.");
        } else {
            System.out.println("HIBA! A kölcsönzés nem sikerült.");
        }

        System.out.println("\n--- ELLENŐRZÉS ---");
        // Nézzük meg, változott-e a készlet az adatbázisban!
        for (Item item : dbHandler.getAllItems()) {
            System.out.println(item);
            // Itt látnod kell: "Kiadva: 2" (vagy több, ha többször futtattad)
        }
    }
}