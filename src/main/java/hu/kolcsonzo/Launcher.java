package hu.kolcsonzo;

public class Launcher {
    public static void main(String[] args) {
        // Ez a trükk: ez az osztály nem örököl a JavaFX-ből,
        // így a Java nem ellenőrzi a modulokat indításkor,
        // csak amikor meghívjuk a tényleges App-ot.
        RentalApp.main(args);
    }
}