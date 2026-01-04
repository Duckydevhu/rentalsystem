package hu.kolcsonzo;

import hu.kolcsonzo.database.DatabaseHandler;
import hu.kolcsonzo.model.Item;
import hu.kolcsonzo.model.Person;
import hu.kolcsonzo.model.Rental;
import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.scene.layout.GridPane;
import javafx.scene.control.Dialog;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;

public class RentalApp extends Application {

    private DatabaseHandler dbHandler;
    private TableView<Item> itemTable; // A táblázat, ami a tételeket mutatja
    private TableView<Person> personTable;

    private ComboBox<Item> itemComboBox;     // Tárgy választó
    private ComboBox<Person> personComboBox; // Személy választó

    private TableView<Rental> rentalTable; // <--- ÚJ

    @Override
    public void start(Stage primaryStage) {
        dbHandler = new DatabaseHandler();
        dbHandler.createNewTable();

        BorderPane root = new BorderPane();
        TabPane tabPane = new TabPane();

        // Fülek létrehozása
        Tab itemsTab = new Tab("Eszközök", createItemsContent());
        itemsTab.setClosable(false);

        Tab peopleTab = new Tab("Ügyfelek", createPeopleContent());
        peopleTab.setClosable(false);

        Tab rentTab = new Tab("Kölcsönzés", createRentContent()); // <--- ÚJ FÜL
        rentTab.setClosable(false);

        tabPane.getTabs().addAll(itemsTab, peopleTab, rentTab);

        // --- PROFI TRÜKK: Tab váltás figyelése ---
        // Amikor a felhasználó váltogat a fülek közt, frissítsünk mindent!
        tabPane.getSelectionModel().selectedItemProperty().addListener((observable, oldTab, newTab) -> {
            if (newTab != null) {
                refreshAllData();
            }
        });

        // Kezdeti feltöltés
        refreshAllData();

        root.setCenter(tabPane);
        Scene scene = new Scene(root, 800, 600);
        primaryStage.setTitle("Kölcsönző Rendszer v1.0");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    /**
     * Ez a metódus építi fel a "Eszközök" fül tartalmát.
     */
    private VBox createItemsContent() {
        VBox layout = new VBox(10); // Függőleges doboz, 10px hely a sorok közt
        layout.setPadding(new Insets(15)); // Margó az ablak szélétől

        // A) CÍM
        Label titleLabel = new Label("Eszközök Kezelése");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        // B) TÁBLÁZAT (A legbonyolultabb rész, de figyelj!)
        itemTable = new TableView<>();

        // Oszlopok definiálása (Mit mutassunk meg az Item objektumból?)
        TableColumn<Item, String> nameCol = new TableColumn<>("Megnevezés");
        // A "name" stringnek meg kell egyeznie az Item osztályban lévő mező nevével!
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));

        TableColumn<Item, String> descCol = new TableColumn<>("Leírás");
        descCol.setCellValueFactory(new PropertyValueFactory<>("description"));

        TableColumn<Item, Integer> totalCol = new TableColumn<>("Összes");
        totalCol.setCellValueFactory(new PropertyValueFactory<>("totalQuantity"));

        TableColumn<Item, Integer> availCol = new TableColumn<>("Elérhető");
        // Figyelem: az Item osztályban getAvailableQuantity() van, de a PropertyValueFactory okos:
        // Ha "availableQuantity"-t írsz, ő megkeresi a "getAvailableQuantity"-t.
        availCol.setCellValueFactory(new PropertyValueFactory<>("availableQuantity"));

        itemTable.getColumns().addAll(nameCol, descCol, totalCol, availCol);

        // Adatok betöltése az adatbázisból
        //refreshTable();
        refreshAllData(); //lecserélem, hogy minden mindenhol frissüljön

        ContextMenu itemMenu = new ContextMenu();
        // 1. SZERKESZTÉS (ÚJ)
        MenuItem editItem = new MenuItem("Szerkesztés");
        editItem.setOnAction(e -> {
            Item selected = itemTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                showEditItemDialog(selected);
            }
        });

        MenuItem deleteItem = new MenuItem("Törlés");
        deleteItem.setOnAction(e -> {
            Item selected = itemTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                boolean success = dbHandler.deleteItem(selected);
                if (success) {
                    refreshAllData();
                } else {
                    showAlert("Nem törölhető", "Ebből a tételből van kiadva példány! Előbb vetesd vissza őket.");
                }
            }
        });

        itemMenu.getItems().addAll(editItem, deleteItem);
        itemTable.setContextMenu(itemMenu);

        // C) ÚJ TÉTEL HOZZÁADÁSA (Űrlap)
        HBox formLayout = new HBox(10); // Vízszintes elrendezés
        TextField nameInput = new TextField();
        nameInput.setPromptText("Megnevezés");

        TextField descInput = new TextField();
        descInput.setPromptText("Leírás");

        TextField qtyInput = new TextField();
        qtyInput.setPromptText("Mennyiség (db)");
        qtyInput.setPrefWidth(100);

        Button addButton = new Button("Hozzáadás");

        // Gomb eseménykezelő (Mi történjen kattintáskor?)
        addButton.setOnAction(e -> {
            try {
                String name = nameInput.getText();
                String desc = descInput.getText();
                int qty = Integer.parseInt(qtyInput.getText());

                if (!name.isEmpty() && qty > 0) {
                    Item newItem = new Item(name, desc, qty);
                    dbHandler.insertItem(newItem); // Mentés DB-be
                    //refreshTable(); // Táblázat frissítése
                    refreshAllData(); //minden mindenhol frissüljön


                    // Mezők törlése
                    nameInput.clear();
                    descInput.clear();
                    qtyInput.clear();
                }
            } catch (NumberFormatException ex) {
                System.out.println("Hiba: A mennyiségnek számnak kell lennie!");
            }
        });

        formLayout.getChildren().addAll(nameInput, descInput, qtyInput, addButton);

        // Mindent berakunk a fő dobozba
        layout.getChildren().addAll(titleLabel, itemTable, formLayout);
        return layout;
    }

    // Segédmetódus a táblázat frissítéséhez --elvileg már nem kell, mert a refreshAllData-t használom
    private void refreshTable() {
        // JavaFX ObservableList kell a táblázatnak
        ObservableList<Item> data = FXCollections.observableArrayList(dbHandler.getAllItems());
        itemTable.setItems(data);
    }

    /**
     * Ez építi fel a "Személyek" fül tartalmát.
     */
    private VBox createPeopleContent() {
        VBox layout = new VBox(10);
        layout.setPadding(new Insets(15));

        Label titleLabel = new Label("Ügyfelek Kezelése");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        // --- TÁBLÁZAT ---
        personTable = new TableView<>();

        // Név oszlop
        TableColumn<Person, String> nameCol = new TableColumn<>("Név");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));

        // Elérhetőség oszlop
        TableColumn<Person, String> contactCol = new TableColumn<>("Elérhetőség");
        contactCol.setCellValueFactory(new PropertyValueFactory<>("contactInfo"));

        personTable.getColumns().addAll(nameCol, contactCol);

        // Adatok betöltése
        refreshPeopleTable();

        ContextMenu personMenu = new ContextMenu();

        // 1. Törlés menüpont
        MenuItem deletePerson = new MenuItem("Törlés");
        deletePerson.setOnAction(e -> {
            Person selected = personTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                boolean success = dbHandler.deletePerson(selected);
                if (success) {
                    refreshAllData();
                } else {
                    showAlert("Nem törölhető", "Ennek a személynek van aktív kölcsönzése! Előbb hozd vissza a tárgyakat.");
                }
            }
        });

        // 2. Szerkesztés menüpont
        MenuItem editPerson = new MenuItem("Szerkesztés");
        editPerson.setOnAction(e -> {
            Person selected = personTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                // Egyedi felugró ablak a szerkesztéshez
                showEditPersonDialog(selected);
            }
        });

        personMenu.getItems().addAll(editPerson, deletePerson);
        personTable.setContextMenu(personMenu);

        // --- ŰRLAP (Új ember felvétele) ---
        HBox formLayout = new HBox(10);

        TextField nameInput = new TextField();
        nameInput.setPromptText("Teljes név");

        TextField contactInput = new TextField();
        contactInput.setPromptText("Telefon / Email");
        contactInput.setPrefWidth(200);

        Button addButton = new Button("Ügyfél mentése");

        addButton.setOnAction(e -> {
            String name = nameInput.getText();
            String contact = contactInput.getText();

            if (!name.isEmpty()) {
                // Ellenőrzés: Létezik már?
                if (dbHandler.personExists(name)) {
                    // Hibaüzenet (Alert ablak)
                    Alert alert = new Alert(Alert.AlertType.WARNING);
                    alert.setTitle("Duplikáció");
                    alert.setHeaderText(null);
                    alert.setContentText("Ez a név már szerepel az adatbázisban!");
                    alert.showAndWait();
                } else {
                    // Mentés
                    Person newPerson = new Person(name, contact);
                    dbHandler.insertPerson(newPerson);
                    refreshPeopleTable();

                    // Mezők törlése
                    nameInput.clear();
                    contactInput.clear();
                }
            }
        });

        formLayout.getChildren().addAll(nameInput, contactInput, addButton);

        layout.getChildren().addAll(titleLabel, personTable, formLayout);
        return layout;
    }

    // Segédmetódus a személyek frissítéséhez
    private void refreshPeopleTable() {
        ObservableList<Person> data = FXCollections.observableArrayList(dbHandler.getAllPersons());
        personTable.setItems(data);
    }

    /**
     * Ez építi fel a Kölcsönzés fül tartalmát.
     */
    private VBox createRentContent() {
        VBox layout = new VBox(10);
        layout.setPadding(new Insets(15));

        Label titleLabel = new Label("Új Kölcsönzés Rögzítése");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        // 1. Tárgy kiválasztása
        Label itemLabel = new Label("Válassz eszközt:");
        itemComboBox = new ComboBox<>();
        itemComboBox.setPrefWidth(300);
        // Itt még üres, majd a Tab váltáskor töltjük fel!

        // 2. Személy kiválasztása
        Label personLabel = new Label("Válassz ügyfelet:");
        personComboBox = new ComboBox<>();
        personComboBox.setPrefWidth(300);

        // 3. Mennyiség
        Label amountLabel = new Label("Mennyiség:");
        TextField amountInput = new TextField();
        amountInput.setPromptText("db");
        amountInput.setMaxWidth(100);

        // 4. Gomb
        Button rentButton = new Button("KÖLCSÖNZÉS INDÍTÁSA");
        rentButton.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-weight: bold;");

        // --- GOMB LOGIKA ---
        rentButton.setOnAction(e -> {
            // Lekérjük a kiválasztott objektumokat
            Item selectedItem = itemComboBox.getValue();
            Person selectedPerson = personComboBox.getValue();
            String amountText = amountInput.getText();

            // Validáció: Minden ki van töltve?
            if (selectedItem == null || selectedPerson == null || amountText.isEmpty()) {
                showAlert("Hiba", "Kérlek tölts ki minden mezőt!");
                return;
            }

            try {
                int amount = Integer.parseInt(amountText);

                // --- JAVÍTÁS ITT ---
                if (amount <= 0) {
                    showAlert("Hiba", "Csak pozitív darabszámot lehet kölcsönözni!");
                    return; // Megállítjuk a folyamatot
                }
                // -------------------

                // Üzleti ellenőrzés: Van elég a készleten?
                // (Bár a DB is ellenőrizné, illik a UI-n is szólni)
                if (amount > selectedItem.getAvailableQuantity()) {
                    showAlert("Készlethiba", "Nincs ennyi elérhető eszköz! (Max: " + selectedItem.getAvailableQuantity() + ")");
                    return;
                }

                // --- TRANZAKCIÓ HÍVÁSA ---
                boolean success = dbHandler.rentItem(selectedItem.getId(), selectedPerson.getId(), amount);

                if (success) {
                    showAlert("Siker", "A kölcsönzés sikeresen rögzítve!");

                    // Mezők alaphelyzetbe állítása
                    amountInput.clear();
                    itemComboBox.getSelectionModel().clearSelection();
                    personComboBox.getSelectionModel().clearSelection();

                    // Frissítjük a listákat (hogy látszódjon a csökkent készlet)
                    refreshAllData();
                } else {
                    showAlert("Hiba", "Adatbázis hiba történt a kölcsönzés során.");
                }

            } catch (NumberFormatException ex) {
                showAlert("Hiba", "A mennyiségnek számnak kell lennie!");
            }
        });

        // --- ÚJ RÉSZ: Kölcsönzések Táblázat ---
        Label listLabel = new Label("Aktív Kölcsönzések:");
        listLabel.setStyle("-fx-font-weight: bold; -fx-padding: 20 0 0 0;"); // Kis térköz felülről

        rentalTable = new TableView<>();

        // 1. Oszlop: Dátum
        TableColumn<Rental, String> dateCol = new TableColumn<>("Dátum");
        dateCol.setCellValueFactory(new PropertyValueFactory<>("formattedDate"));

        // 2. Oszlop: Eszköz neve (Itt használjuk az új mezőt!)
        TableColumn<Rental, String> itemCol = new TableColumn<>("Eszköz");
        itemCol.setCellValueFactory(new PropertyValueFactory<>("itemName"));

        // 3. Oszlop: Személy neve
        TableColumn<Rental, String> personCol = new TableColumn<>("Ügyfél");
        personCol.setCellValueFactory(new PropertyValueFactory<>("personName"));

        // 4. Oszlop: Mennyiség
        TableColumn<Rental, Integer> amountCol = new TableColumn<>("Db");
        amountCol.setCellValueFactory(new PropertyValueFactory<>("amount"));

        rentalTable.getColumns().addAll(dateCol, itemCol, personCol, amountCol);
        rentalTable.setPrefHeight(300); // Legyen elég magas

        // Végül adjuk hozzá a layout-hoz (Figyeld a sorrendet!)
        layout.getChildren().addAll(
                titleLabel,
                new Separator(),
                itemLabel, itemComboBox,
                personLabel, personComboBox,
                amountLabel, amountInput,
                new Separator(),
                rentButton,
                // --- ÚJ ELEMEK ---
                listLabel,
                rentalTable
        );

        ContextMenu rentalMenu = new ContextMenu();
        MenuItem returnItem = new MenuItem("Visszavétel (Törlés)");

        returnItem.setOnAction(e -> {
            Rental selected = rentalTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                // Törlés az adatbázisból (és készlet korrekció)
                dbHandler.deleteRental(selected);
                refreshAllData();
                showAlert("Siker", "Az eszközt visszavettük, a készlet frissült.");
            }
        });

        rentalMenu.getItems().add(returnItem);
        rentalTable.setContextMenu(rentalMenu);

        return layout;
    }

    // Segédmetódus a gyors üzenetekhez
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    /**
     * Ez a metódus frissíti az összes táblázatot és legördülő listát
     * az adatbázis aktuális állapota alapján.
     */
    private void refreshAllData() {
        // 1. Táblázatok frissítése
        if (itemTable != null) {
            itemTable.setItems(FXCollections.observableArrayList(dbHandler.getAllItems()));
        }
        if (personTable != null) {
            personTable.setItems(FXCollections.observableArrayList(dbHandler.getAllPersons()));
        }

        // 2. Legördülő listák frissítése (Kölcsönzés fül)
        if (itemComboBox != null) {
            itemComboBox.setItems(FXCollections.observableArrayList(dbHandler.getAllItems()));
        }
        if (personComboBox != null) {
            personComboBox.setItems(FXCollections.observableArrayList(dbHandler.getAllPersons()));
        }

        // 3. Kölcsönzés tábla frissítése (ÚJ)
        if (rentalTable != null) {
            rentalTable.setItems(FXCollections.observableArrayList(dbHandler.getAllRentals()));
        }
    }

    public static void main(String[] args) {
        launch(args);
    }

    /**
     * Felugró ablak személy szerkesztéséhez
     */
    private void showEditPersonDialog(Person person) {
        Dialog<Person> dialog = new Dialog<>();
        dialog.setTitle("Szerkesztés");
        dialog.setHeaderText("Adatok módosítása: " + person.getName());

        // Gombok (Mentés és Mégse)
        ButtonType saveButtonType = new ButtonType("Mentés", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        // Űrlap
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField nameField = new TextField(person.getName());
        TextField contactField = new TextField(person.getContactInfo());

        grid.add(new Label("Név:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Elérhetőség:"), 0, 1);
        grid.add(contactField, 1, 1);

        dialog.getDialogPane().setContent(grid);

        // Eredmény konvertálása, amikor a Mentésre kattint
        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                person.setName(nameField.getText());
                person.setContactInfo(contactField.getText());
                return person;
            }
            return null;
        });

        // Megjelenítés és várakozás
        dialog.showAndWait().ifPresent(updatedPerson -> {
            dbHandler.updatePerson(updatedPerson); // Mentés DB-be
            refreshAllData(); // Táblázat frissítése
        });
    }

    /**
     * Felugró ablak Tétel szerkesztéséhez
     */
    private void showEditItemDialog(Item item) {
        Dialog<Item> dialog = new Dialog<>();
        dialog.setTitle("Eszköz szerkesztése");
        dialog.setHeaderText("Adatok módosítása: " + item.getName());

        ButtonType saveButtonType = new ButtonType("Mentés", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField nameField = new TextField(item.getName());
        TextField descField = new TextField(item.getDescription());
        TextField qtyField = new TextField(String.valueOf(item.getTotalQuantity()));

        grid.add(new Label("Megnevezés:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label("Leírás:"), 0, 1);
        grid.add(descField, 1, 1);
        grid.add(new Label("Teljes készlet (db):"), 0, 2);
        grid.add(qtyField, 1, 2);

        // Segítség: mutassuk meg, mennyi van kiadva, hogy tudja, meddig mehet le
        Label infoLabel = new Label("(Jelenleg kiadva: " + item.getRentedQuantity() + " db)");
        grid.add(infoLabel, 1, 3);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                try {
                    // Adatok frissítése az objektumban
                    item.setName(nameField.getText());
                    item.setDescription(descField.getText());
                    int newTotal = Integer.parseInt(qtyField.getText());
                    item.setTotalQuantity(newTotal); // Ez a setter már tartalmazhat logikát
                    return item;
                } catch (NumberFormatException e) {
                    showAlert("Hiba", "A mennyiségnek számnak kell lennie!");
                }
            }
            return null;
        });

        dialog.showAndWait().ifPresent(updatedItem -> {
            // Megpróbáljuk elmenteni az adatbázisba
            boolean success = dbHandler.updateItem(updatedItem);

            if (success) {
                refreshAllData();
            } else {
                showAlert("Sikertelen módosítás",
                        "Nem csökkentheted a készletet a már kiadott mennyiség (" + item.getRentedQuantity() + " db) alá!");
                // Mivel az objektumot már módosítottuk a memóriában, de a DB elutasította,
                // frissítsük vissza az eredeti állapotra az adatbázisból:
                refreshAllData();
            }
        });
    }
}