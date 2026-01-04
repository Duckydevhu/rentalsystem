package hu.kolcsonzo.database;

import hu.kolcsonzo.model.Item;
import hu.kolcsonzo.model.Person;
import hu.kolcsonzo.model.Rental; // <--- ÚJ
import java.time.LocalDateTime;   // <--- ÚJ

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DatabaseHandler {

    // Az adatbázis elérési útja
    private static final String CONNECTION_STRING = "jdbc:sqlite:rental.db";

    // Kapcsolódás
    private Connection connect() throws SQLException {
        return DriverManager.getConnection(CONNECTION_STRING);
    }

    // Tábla létrehozása
    public void createNewTable() {
        // 1. Tétel tábla SQL
        String sqlItems = "CREATE TABLE IF NOT EXISTS items (\n"
                + " id INTEGER PRIMARY KEY AUTOINCREMENT,\n"
                + " name TEXT NOT NULL,\n"
                + " description TEXT,\n"
                + " total_qty INTEGER,\n"
                + " rented_qty INTEGER\n"
                + ");";

        // 2. Személy tábla SQL (ÚJ!)
        String sqlPersons = "CREATE TABLE IF NOT EXISTS persons (\n"
                + " id INTEGER PRIMARY KEY AUTOINCREMENT,\n"
                + " name TEXT NOT NULL,\n"
                + " contact_info TEXT\n"
                + ");";

        // 3. Kölcsönzések tábla (A híd)
        String sqlRentals = "CREATE TABLE IF NOT EXISTS rentals (\n"
                + " id INTEGER PRIMARY KEY AUTOINCREMENT,\n"
                + " item_id INTEGER NOT NULL,\n"
                + " person_id INTEGER NOT NULL,\n"
                + " amount INTEGER NOT NULL,\n"
                + " rent_date TEXT NOT NULL,\n"
                + " FOREIGN KEY (item_id) REFERENCES items (id),\n"
                + " FOREIGN KEY (person_id) REFERENCES persons (id)\n"
                + ");";

        try (Connection conn = this.connect();
             Statement stmt = conn.createStatement()) {

            stmt.execute(sqlItems);
            stmt.execute(sqlPersons);
            stmt.execute(sqlRentals);

        } catch (SQLException e) {
            System.out.println("Hiba a táblák létrehozásakor: " + e.getMessage());
        }
    }

    // Új tétel beszúrása
    public void insertItem(Item item) {
        String sql = "INSERT INTO items(name, description, total_qty, rented_qty) VALUES(?,?,?,?)";

        try (Connection conn = this.connect();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, item.getName());
            pstmt.setString(2, item.getDescription());
            pstmt.setInt(3, item.getTotalQuantity());
            pstmt.setInt(4, 0);

            pstmt.executeUpdate();
            // Itt kivettem a konzolra írást, mert a Main-ben kezeljük a visszajelzést

        } catch (SQLException e) {
            System.out.println("Hiba a mentéskor: " + e.getMessage());
        }
    }

    // Összes tétel lekérdezése
    public List<Item> getAllItems() {
        List<Item> items = new ArrayList<>();
        String sql = "SELECT * FROM items";

        try (Connection conn = this.connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                int id = rs.getInt("id"); // <--- EZT OLVASSUK KI
                String name = rs.getString("name");
                String desc = rs.getString("description");
                int total = rs.getInt("total_qty");
                int rented = rs.getInt("rented_qty");

                Item item = new Item(name, desc, total);
                item.setId(id); // <--- ÉS EZT AZ EGY SORT KELL HOZZÁADNI!
                item.setRentedQuantity(rented);
                items.add(item);
            }
        } catch (SQLException e) {
            System.out.println("Hiba a lekérdezéskor: " + e.getMessage());
        }
        return items;
    }

    // EZ HIÁNYZOTT: Ellenőrzi, hogy létezik-e már a tétel
    public boolean itemExists(String name) {
        String sql = "SELECT count(*) FROM items WHERE name = ?";

        try (Connection conn = this.connect();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, name);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                int count = rs.getInt(1);
                return count > 0;
            }

        } catch (SQLException e) {
            System.out.println("Hiba az ellenőrzéskor: " + e.getMessage());
        }
        return false;
    }

    // --- SZEMÉLYEK KEZELÉSE ---

    public void insertPerson(Person person) {
        String sql = "INSERT INTO persons(name, contact_info) VALUES(?,?)";

        try (Connection conn = this.connect();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, person.getName());
            pstmt.setString(2, person.getContactInfo());
            pstmt.executeUpdate();

        } catch (SQLException e) {
            System.out.println("Hiba a személy mentésekor: " + e.getMessage());
        }
    }

    public List<Person> getAllPersons() {
        List<Person> people = new ArrayList<>();
        String sql = "SELECT * FROM persons";

        try (Connection conn = this.connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                int id = rs.getInt("id"); // <--- ID KIOLVASÁSA
                String name = rs.getString("name");
                String contact = rs.getString("contact_info");

                Person person = new Person(name, contact);
                person.setId(id); // <--- ID BEÁLLÍTÁSA
                people.add(person);
            }
        } catch (SQLException e) {
            System.out.println("Hiba a személyek lekérdezésekor: " + e.getMessage());
        }
        return people;
    }

    public boolean personExists(String name) {
        String sql = "SELECT count(*) FROM persons WHERE name = ?";
        try (Connection conn = this.connect();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, name);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            System.out.println("Hiba az ellenőrzéskor: " + e.getMessage());
        }
        return false;
    }

    // --- KÖLCSÖNZÉS KEZELÉSE (TRANZAKCIÓ) ---

    public boolean rentItem(int itemId, int personId, int amount) {
        // Két SQL parancsunk lesz:
        // 1. Beszúrni a kölcsönzést
        String insertRentalSql = "INSERT INTO rentals(item_id, person_id, amount, rent_date) VALUES(?,?,?,?)";
        // 2. Növelni a kiadott mennyiséget a tárgynál
        String updateItemSql = "UPDATE items SET rented_qty = rented_qty + ? WHERE id = ?";

        Connection conn = null;

        try {
            conn = this.connect();
            // KIKAPCSOLJUK az automatikus mentést. Innentől mi irányítunk.
            conn.setAutoCommit(false);

            // 1. Lépés: Rögzítjük a kölcsönzést
            try (PreparedStatement pstmt1 = conn.prepareStatement(insertRentalSql)) {
                pstmt1.setInt(1, itemId);
                pstmt1.setInt(2, personId);
                pstmt1.setInt(3, amount);
                pstmt1.setString(4, LocalDateTime.now().toString()); // ISO formátum
                pstmt1.executeUpdate();
            }

            // 2. Lépés: Frissítjük a készletet
            try (PreparedStatement pstmt2 = conn.prepareStatement(updateItemSql)) {
                pstmt2.setInt(1, amount); // Ennyivel növeljük a kiadottat
                pstmt2.setInt(2, itemId); // Ennek a tárgynak
                pstmt2.executeUpdate();
            }

            // Ha idáig eljutottunk hiba nélkül, akkor VÉGLEGESÍTJÜK (Commit)
            conn.commit();
            System.out.println("Sikeres kölcsönzés tranzakció!");
            return true;

        } catch (SQLException e) {
            // Ha BÁRMI hiba történt közben, VISSZAVONJUK az egészet (Rollback)
            System.out.println("Hiba a tranzakcióban, visszavonás... " + e.getMessage());
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    System.out.println("Rollback hiba: " + ex.getMessage());
                }
            }
            return false;
        } finally {
            // Végül visszaállítjuk az eredeti állapotot és bezárjuk
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException e) {
                    System.out.println("Lezárási hiba: " + e.getMessage());
                }
            }
        }
    }

    /**
     * Visszaadja a kölcsönzéseket, BELEÉRTVE a neveket is a kapcsolódó táblákból.
     */
    public List<Rental> getAllRentals() {
        List<Rental> rentals = new ArrayList<>();

        // SQL JOIN: Összefűzzük a rentals, items és persons táblákat az ID-k alapján
        String sql = "SELECT r.id, r.item_id, r.person_id, r.amount, r.rent_date, " +
                "i.name AS item_name, p.name AS person_name " +
                "FROM rentals r " +
                "JOIN items i ON r.item_id = i.id " +
                "JOIN persons p ON r.person_id = p.id";

        try (Connection conn = this.connect();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                // Alapadatok
                int id = rs.getInt("id");
                int itemId = rs.getInt("item_id");
                int personId = rs.getInt("person_id");
                int amount = rs.getInt("amount");
                String dateStr = rs.getString("rent_date");

                // Nevek (amiket a JOIN hozott)
                String iName = rs.getString("item_name");
                String pName = rs.getString("person_name");

                // Objektum összerakása
                Rental rental = new Rental(id, itemId, personId, amount, dateStr);

                // Beállítjuk a neveket is a megjelenítéshez
                rental.setItemName(iName);
                rental.setPersonName(pName);

                rentals.add(rental);
            }
        } catch (SQLException e) {
            System.out.println("Hiba a kölcsönzések lekérdezésekor: " + e.getMessage());
        }
        return rentals;
    }

    // --- TÖRLÉS ÉS MÓDOSÍTÁS (ÚJ) ---

    // 1. Tétel törlése (Biztonságos)
    public boolean deleteItem(Item item) {
        // Először ellenőrizzük, van-e aktív kölcsönzés rá!
        if (isItemRented(item.getId())) {
            System.out.println("Nem törölhető: Van aktív kölcsönzés erre a tételre.");
            return false;
        }

        String sql = "DELETE FROM items WHERE id = ?";
        try (Connection conn = this.connect();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, item.getId());
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.out.println("Hiba a törlésnél: " + e.getMessage());
            return false;
        }
    }

    // Segédmetódus: Ellenőrzi, van-e kölcsönzés az eszközön
    private boolean isItemRented(int itemId) {
        String sql = "SELECT count(*) FROM rentals WHERE item_id = ?";
        try (Connection conn = this.connect();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, itemId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) return rs.getInt(1) > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    // 2. Személy törlése (Biztonságos)
    public boolean deletePerson(Person person) {
        // Van-e nála valami?
        String checkSql = "SELECT count(*) FROM rentals WHERE person_id = ?";
        try (Connection conn = this.connect();
             PreparedStatement pstmt = conn.prepareStatement(checkSql)) {
            pstmt.setInt(1, person.getId());
            ResultSet rs = pstmt.executeQuery();
            if (rs.next() && rs.getInt(1) > 0) {
                return false; // Nem törölhető, van nála cucc!
            }
        } catch (SQLException e) { return false; }

        String sql = "DELETE FROM persons WHERE id = ?";
        try (Connection conn = this.connect();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, person.getId());
            pstmt.executeUpdate();
            return true;
        } catch (SQLException e) { return false; }
    }

    // 3. Kölcsönzés törlése (Ez a "Visszahozatal" funkció)
    // Ha törlünk egy sort a rental táblából, vissza kell állítani a készletet!
    public void deleteRental(Rental rental) {
        String deleteSql = "DELETE FROM rentals WHERE id = ?";
        String updateItemSql = "UPDATE items SET rented_qty = rented_qty - ? WHERE id = ?";

        try (Connection conn = this.connect()) {
            conn.setAutoCommit(false); // Tranzakció indítása

            // 1. Kölcsönzés törlése
            try (PreparedStatement pstmt1 = conn.prepareStatement(deleteSql)) {
                pstmt1.setInt(1, rental.getId()); // Itt feltételezzük, hogy a Rental osztályban van getId()!
                pstmt1.executeUpdate();
            }

            // 2. Készlet helyreállítása (rented_qty csökkentése)
            try (PreparedStatement pstmt2 = conn.prepareStatement(updateItemSql)) {
                pstmt2.setInt(1, rental.getAmount());
                pstmt2.setInt(2, rental.getItemId());
                pstmt2.executeUpdate();
            }

            conn.commit();
        } catch (SQLException e) {
            System.out.println("Hiba a kölcsönzés törlésekor: " + e.getMessage());
        }
    }

    // 4. Szerkesztés (Update)
    public void updatePerson(Person person) {
        String sql = "UPDATE persons SET name = ?, contact_info = ? WHERE id = ?";
        try (Connection conn = this.connect();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, person.getName());
            pstmt.setString(2, person.getContactInfo());
            pstmt.setInt(3, person.getId());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.out.println("Update hiba: " + e.getMessage());
        }
    }

    // 5. Tétel szerkesztése (Update)
    public boolean updateItem(Item item) {
        // Biztonsági ellenőrzés:
        // Nem csökkenthetjük a teljes készletet a már kiadott mennyiség alá!
        if (item.getTotalQuantity() < item.getRentedQuantity()) {
            System.out.println("Hiba: A teljes készlet nem lehet kevesebb, mint a kiadott mennyiség!");
            return false;
        }

        String sql = "UPDATE items SET name = ?, description = ?, total_qty = ? WHERE id = ?";

        try (Connection conn = this.connect();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, item.getName());
            pstmt.setString(2, item.getDescription());
            pstmt.setInt(3, item.getTotalQuantity());
            pstmt.setInt(4, item.getId());

            pstmt.executeUpdate();
            return true;

        } catch (SQLException e) {
            System.out.println("Item update hiba: " + e.getMessage());
            return false;
        }
    }

}