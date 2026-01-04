package hu.kolcsonzo.model;

public class Person {
    private int id;
    private String name;
    private String contactInfo; // Pl. telefonszám vagy email, opcionális

    // Konstruktor
    public Person(String name, String contactInfo) {
        this.name = name;
        this.contactInfo = contactInfo;
    }

    // Getterek
    public String getName() { return name; }
    public String getContactInfo() { return contactInfo; }
    public void setId(int id) { this.id = id; }
    public int getId() {
        return id;
    }

    // Setterek (ha később szerkeszteni kellene)
    public void setName(String name) { this.name = name; }
    public void setContactInfo(String contactInfo) { this.contactInfo = contactInfo; }

    @Override
    public String toString() {
        return String.format("Személy: %s (Kapcsolat: %s)", name, contactInfo);
    }
}