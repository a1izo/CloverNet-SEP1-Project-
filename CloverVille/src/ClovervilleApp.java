import java.nio.file.Path;
import java.nio.file.Files;

import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;
import javafx.util.StringConverter;

public class ClovervilleApp extends Application {

  private Path dataJsonPath;
  private Cloverville cloverville;

  private final ObservableList<Resident> residents = FXCollections.observableArrayList();
  private final ObservableList<CommunalTask> communalTasks = FXCollections.observableArrayList();
  private final ObservableList<GreenTask> greenTasks = FXCollections.observableArrayList();
  private final ObservableList<TradeOffers> trades = FXCollections.observableArrayList();
  private final ObservableList<Milestone> milestones = FXCollections.observableArrayList();

  private final Label communityPointsLabel = new Label();

  private String appStylesheetUri;

  private Timeline resetScheduleTimeline;
  private Timeline communalTaskRespawnTimeline;

  public static void main(String[] args) {
    launch(args);
  }

  @Override
  public void start(Stage stage) {
    dataJsonPath = DataJsonStore.findDataJsonPath();
    cloverville = DataJsonStore.loadOrCreate(dataJsonPath);

    startResetSchedulerFromModel();

    startCommunalTaskRespawnScheduler();

    refreshAll();

    DataJsonStore.save(dataJsonPath, cloverville);
    refreshAll();

    TabPane tabs = new TabPane();
    tabs.getTabs().add(makeResidentsTab());
    tabs.getTabs().add(makeTasksTab());
    tabs.getTabs().add(makeGreenTasksTab());
    tabs.getTabs().add(makeTradesTab());
    tabs.getTabs().add(makeMilestonesTab());
    tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

    VBox root = new VBox(10, communityPointsLabel, tabs);
    root.getStyleClass().add("clovernet-root");
    communityPointsLabel.getStyleClass().add("clovernet-banner");
    root.setPadding(new Insets(12));

    Scene scene = new Scene(root, 980, 650);
    applyAppStyles(scene);
    stage.setTitle("CloverNet");
    stage.setScene(scene);
    stage.show();
  }

  private void applyAppStyles(Scene scene) {
    if (scene == null) return;
    if (appStylesheetUri == null) {
      appStylesheetUri = resolveAppStylesheetUri();
    }
    if (appStylesheetUri != null && !scene.getStylesheets().contains(appStylesheetUri)) {
      scene.getStylesheets().add(appStylesheetUri);
    }
  }

  private String resolveAppStylesheetUri() {
    try {
      if (dataJsonPath == null) return null;
      Path css = dataJsonPath.getParent().resolve("css").resolve("clovernet-javafx.css");
      if (!Files.exists(css)) return null;
      return css.toUri().toString();
    } catch (Exception ignored) {
      return null;
    }
  }

  private void startResetSchedulerFromModel() {
    if (cloverville != null && cloverville.hasPersonalPointsResetSchedule()) {
      scheduleResetInternal(
          cloverville.getNextPersonalPointsResetDate(),
          cloverville.getPersonalPointsResetUnit(),
          cloverville.getPersonalPointsResetInterval());
    }
  }

  private void refreshAll() {
    cloverville.processDueScheduledCommunalTasks();
    residents.setAll(cloverville.getResidents());
    communalTasks.setAll(cloverville.getCommunalTasks());
    greenTasks.setAll(cloverville.getGreenTasks());
    trades.setAll(cloverville.getTradeOffers());
    milestones.setAll(cloverville.getCommunalPoints().getMilestones());
    communityPointsLabel.setText("Community points: " + cloverville.getCommunalPoints().getTotalPoints());
  }

  private void autosaveAndRefresh() {
    cloverville.processDueScheduledCommunalTasks();
    DataJsonStore.save(dataJsonPath, cloverville);
    refreshAll();
  }

  private void startCommunalTaskRespawnScheduler() {
    if (communalTaskRespawnTimeline != null) {
      communalTaskRespawnTimeline.stop();
    }
    communalTaskRespawnTimeline = new Timeline(new KeyFrame(Duration.seconds(30), evt -> {
      try {
        if (cloverville == null) return;
        boolean changed = cloverville.processDueScheduledCommunalTasks();
        if (changed) {
          autosaveAndRefresh();
        }
      } catch (Exception ex) {
        showError("Task schedule failed", ex.getMessage());
        if (communalTaskRespawnTimeline != null) communalTaskRespawnTimeline.stop();
      }
    }));
    communalTaskRespawnTimeline.setCycleCount(Timeline.INDEFINITE);
    communalTaskRespawnTimeline.play();
  }

  private Tab makeResidentsTab() {
    TableView<Resident> table = new TableView<>(residents);
    table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

    TableColumn<Resident, String> nameCol = new TableColumn<>("Name");
    nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));

    TableColumn<Resident, Integer> personalCol = new TableColumn<>("Personal Points");
    personalCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleObjectProperty<>(cell.getValue().getPersonalPoints()));

    TableColumn<Resident, Integer> greenCol = new TableColumn<>("Green Points");
    greenCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleObjectProperty<>(cell.getValue().getGreenPoints()));

    TableColumn<Resident, String> birthdayCol = new TableColumn<>("Birthday");
    birthdayCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(formatBirthday(cell.getValue().getDateOfBirth())));

    table.getColumns().addAll(nameCol, personalCol, greenCol, birthdayCol);

    TextField nameField = new TextField();
    nameField.setPromptText("Name");

    TextField personalField = new TextField();
    personalField.setPromptText("Personal points");

    TextField greenField = new TextField();
    greenField.setPromptText("Green points");

    TextField birthdayField = new TextField();
    birthdayField.setPromptText("Birthday (DD-MM-YYYY)");

    Button addBtn = new Button("Add");
    addBtn.getStyleClass().add("primary");

    Button updateBtn = new Button("Update Selected");
    updateBtn.getStyleClass().add("primary");

    Button deleteBtn = new Button("Delete Selected");
    deleteBtn.getStyleClass().add("danger");

    Button resetBtn = new Button("Reset Personal Points");
    resetBtn.getStyleClass().add("danger");

    table.getSelectionModel().selectedItemProperty().addListener((obs, oldV, sel) -> {
      if (sel == null) return;
      nameField.setText(sel.getName());
      personalField.setText(String.valueOf(sel.getPersonalPoints()));
      greenField.setText(String.valueOf(sel.getGreenPoints()));
      birthdayField.setText(formatBirthday(sel.getDateOfBirth()));
    });

    addBtn.setOnAction(e -> {
      try {
        String name = nameField.getText();
        requireFullName(name);
        int personal = parseInt(personalField.getText(), 0);
        int green = parseInt(greenField.getText(), 0);
        Date dob = parseBirthdayStrict(birthdayField.getText());
        cloverville.addResident(new Resident(name.trim(), personal, green, dob));
        autosaveAndRefresh();
      } catch (Exception ex) {
        showError("Add resident failed", ex.getMessage());
      }
    });

    updateBtn.setOnAction(e -> {
      Resident selected = table.getSelectionModel().getSelectedItem();
      if (selected == null) {
        showError("Update resident failed", "Select a resident first");
        return;
      }
      try {
        String newName = nameField.getText();
        requireFullName(newName);
        int personal = parseInt(personalField.getText(), selected.getPersonalPoints());
        int green = parseInt(greenField.getText(), selected.getGreenPoints());
        Date dob = parseBirthdayStrict(birthdayField.getText());
        cloverville.editResident(selected.getName(), newName, personal, green, dob);
        autosaveAndRefresh();
      } catch (Exception ex) {
        showError("Update resident failed", ex.getMessage());
      }
    });

    deleteBtn.setOnAction(e -> {
      Resident selected = table.getSelectionModel().getSelectedItem();
      if (selected == null) {
        showError("Delete resident failed", "Select a resident first");
        return;
      }
      cloverville.deleteResident(selected.getName());
      autosaveAndRefresh();
    });

    resetBtn.setOnAction(e -> {
      openResetPersonalPointsWindow();
    });

    FlowPane form = new FlowPane(12, 8);
    form.getStyleClass().add("clovernet-form");
    form.setPrefWrapLength(920);
    nameField.setPrefColumnCount(18);
    personalField.setPrefColumnCount(10);
    greenField.setPrefColumnCount(10);
    birthdayField.setPrefColumnCount(14);
    form.getChildren().addAll(
      fieldBox("Name", nameField),
      fieldBox("Personal", personalField),
      fieldBox("Green", greenField),
      fieldBox("Birthday (DD-MM-YYYY)", birthdayField));

    HBox buttons = new HBox(8, addBtn, updateBtn, deleteBtn, resetBtn);

    VBox content = new VBox(10, table, new Separator(), form, buttons);
    content.getStyleClass().add("clovernet-content");
    content.setPadding(new Insets(10));

    VBox.setVgrow(table, Priority.ALWAYS);

    Tab tab = new Tab("Residents");
    tab.setContent(content);
    return tab;
  }

  private Date parseBirthday(String text) {
    if (text == null) return null;
    String s = text.trim();
    if (s.isEmpty()) return null;
    String[] parts = s.split("[^0-9]+");
    if (parts.length != 3) return null;
    try {
      int day;
      int month;
      int year;
      if (parts[0].length() == 4) {
        year = Integer.parseInt(parts[0]);
        month = Integer.parseInt(parts[1]);
        day = Integer.parseInt(parts[2]);
      } else {
        day = Integer.parseInt(parts[0]);
        month = Integer.parseInt(parts[1]);
        year = Integer.parseInt(parts[2]);
      }
      Date d = new Date(day, month, year);
      return d.isValid() ? d : null;
    } catch (Exception e) {
      return null;
    }
  }

  private Date parseBirthdayStrict(String text) {
    Date dob = parseBirthday(text);
    if (dob == null) {
      throw new IllegalArgumentException("Birthday is required (DD-MM-YYYY)");
    }
    return dob;
  }

  private Date parseRequiredDateStrict(String text, String fieldLabel) {
    Date d = parseBirthday(text);
    if (d == null) {
      String label = fieldLabel == null ? "Date" : fieldLabel;
      throw new IllegalArgumentException(label + " is required (DD-MM-YYYY)");
    }
    return d;
  }

  private void requireFullName(String name) {
    if (name == null) throw new IllegalArgumentException("Name is required");
    String s = name.trim();
    if (s.isEmpty()) throw new IllegalArgumentException("Name is required");
    String[] parts = s.split("\\s+");
    if (parts.length < 2) {
      throw new IllegalArgumentException("Please enter a first and last name");
    }
  }

  private String formatBirthday(Date dob) {
    if (dob == null) return "";
    return String.format("%02d-%02d-%04d", dob.getDay(), dob.getMonth(), dob.getYear());
  }

  private void openResetPersonalPointsWindow() {
    Stage dialog = new Stage();
    dialog.initModality(Modality.APPLICATION_MODAL);
    dialog.setTitle("Reset Personal Points");

    Label info = new Label(
        "Choose how to reset personal points.\n" +
            "- Reset now: transfers all personal points into green/community points and sets personal points to 0.\n" +
        "- Schedule: automatically does the same every N weeks/months.");
    info.setWrapText(true);

    Button resetNow = new Button("Reset personal points now");
    resetNow.getStyleClass().add("danger");
    resetNow.setOnAction(e -> {
      cloverville.resetResidentsPersonalPoints();
      autosaveAndRefresh();
      dialog.close();
    });

    Separator sep = new Separator();

    TextField startDateField = new TextField();
    startDateField.setPromptText("Next reset date (DD-MM-YYYY)");

    ComboBox<String> unitBox = new ComboBox<>(FXCollections.observableArrayList("weeks", "months"));
    unitBox.getSelectionModel().select("months");

    Spinner<Integer> intervalSpinner = new Spinner<>(1, 365, 1);
    intervalSpinner.setEditable(true);

    if (cloverville.hasPersonalPointsResetSchedule()) {
      startDateField.setText(formatBirthday(cloverville.getNextPersonalPointsResetDate()));
      String unit = cloverville.getPersonalPointsResetUnit();
      if (unit != null && ("weeks".equalsIgnoreCase(unit) || "months".equalsIgnoreCase(unit))) {
        unitBox.getSelectionModel().select(unit.toLowerCase());
      }
      int interval = cloverville.getPersonalPointsResetInterval();
      if (interval > 0) {
        intervalSpinner.getValueFactory().setValue(interval);
      }
    }

    Button scheduleBtn = new Button("Schedule reset");
    scheduleBtn.getStyleClass().add("primary");
    scheduleBtn.setOnAction(e -> {
      try {
        Date start = parseRequiredDateStrict(startDateField.getText(), "Next reset date");
        int interval = intervalSpinner.getValue();
        String unit = unitBox.getValue();
        scheduleReset(start, unit, interval);
        dialog.close();
      } catch (Exception ex) {
        showError("Schedule failed", ex.getMessage());
      }
    });

    GridPane scheduleGrid = new GridPane();
    scheduleGrid.setHgap(8);
    scheduleGrid.setVgap(8);
    scheduleGrid.addRow(0, new Label("Next reset date:"), startDateField);
    scheduleGrid.addRow(1, new Label("Every:"), intervalSpinner, unitBox);

    VBox root = new VBox(12, info, resetNow, sep, new Label("Schedule"), scheduleGrid, scheduleBtn);
    root.getStyleClass().add("clovernet-root");
    root.setPadding(new Insets(12));

    Scene scene = new Scene(root, 560, 260);
    applyAppStyles(scene);
    dialog.setScene(scene);
    dialog.showAndWait();
  }

  private void scheduleReset(Date nextDate, String unit, int interval) {
    cloverville.setPersonalPointsResetSchedule(nextDate, unit, interval);
    autosaveAndRefresh();
    scheduleResetInternal(nextDate, unit, interval);
  }

  private void scheduleResetInternal(Date nextDate, String unit, int interval) {
    if (nextDate == null || !nextDate.isValid()) {
      throw new IllegalArgumentException("Next reset date must be a valid date");
    }
    if (interval <= 0) {
      throw new IllegalArgumentException("Interval must be positive");
    }
    String u = unit == null ? "" : unit.trim().toLowerCase();
    if (!"weeks".equals(u) && !"months".equals(u)) {
      throw new IllegalArgumentException("Unit must be weeks or months");
    }

    if (resetScheduleTimeline != null) {
      resetScheduleTimeline.stop();
    }

    resetScheduleTimeline = new Timeline(new KeyFrame(Duration.seconds(30), evt -> {
      try {
        if (!cloverville.hasPersonalPointsResetSchedule()) return;
        Date dueDate = cloverville.getNextPersonalPointsResetDate();
        if (dueDate == null) return;
        java.time.LocalDate today = java.time.LocalDate.now();
        java.time.LocalDate due = dueDate.toLocalDate();
        if (!today.isBefore(due)) {
          cloverville.resetResidentsPersonalPoints();

          Date newNext;
          if ("weeks".equalsIgnoreCase(cloverville.getPersonalPointsResetUnit())) {
            newNext = dueDate.plusWeeks(cloverville.getPersonalPointsResetInterval());
          } else {
            newNext = dueDate.plusMonths(cloverville.getPersonalPointsResetInterval());
          }
          cloverville.setPersonalPointsResetSchedule(
              newNext,
              cloverville.getPersonalPointsResetUnit(),
              cloverville.getPersonalPointsResetInterval());

          autosaveAndRefresh();
        }
      } catch (Exception ex) {
        showError("Scheduled reset failed", ex.getMessage());
        if (resetScheduleTimeline != null) resetScheduleTimeline.stop();
      }
    }));
    resetScheduleTimeline.setCycleCount(Timeline.INDEFINITE);
    resetScheduleTimeline.play();
  }

  private Tab makeTasksTab() {
    TableView<CommunalTask> table = new TableView<>(communalTasks);
    table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

    TableColumn<CommunalTask, String> nameCol = new TableColumn<>("Name");
    nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));

    TableColumn<CommunalTask, Integer> pointsCol = new TableColumn<>("Points");
    pointsCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleObjectProperty<>(cell.getValue().getPoints()));

    TableColumn<CommunalTask, String> typeCol = new TableColumn<>("Type");
    typeCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().getType()));

    TableColumn<CommunalTask, String> freqCol = new TableColumn<>("Frequency");
    freqCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().getFrequency()));

    TableColumn<CommunalTask, Integer> spotsCol = new TableColumn<>("Spots");
    spotsCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleObjectProperty<>(cell.getValue().getSpots()));

    TableColumn<CommunalTask, Double> hoursCol = new TableColumn<>("Hours");
    hoursCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleObjectProperty<>(cell.getValue().getTimeHours()));

    table.getColumns().addAll(nameCol, pointsCol, typeCol, freqCol, spotsCol, hoursCol);

    TextField nameField = new TextField();
    nameField.setPromptText("Task name");

    TextField descField = new TextField();
    descField.setPromptText("Description");

    TextField pointsField = new TextField();
    pointsField.setPromptText("Points");

    TextField hoursField = new TextField();
    hoursField.setPromptText("Time hours (optional)");

    ComboBox<String> freqBox = new ComboBox<>(FXCollections.observableArrayList("daily", "weekly", "monthly"));
    freqBox.getSelectionModel().selectFirst();

    TextField spotsField = new TextField();
    spotsField.setPromptText("Spots (default 1)");

    ComboBox<String> typeBox = new ComboBox<>(FXCollections.observableArrayList("maintenance", "food", "garden", "community"));
    typeBox.getSelectionModel().selectFirst();

    Button addBtn = new Button("Add Task");
    Button deleteBtn = new Button("Delete Selected");
    addBtn.getStyleClass().add("primary");
    deleteBtn.getStyleClass().add("danger");

    ComboBox<Resident> residentBox = new ComboBox<>(residents);
    residentBox.setPromptText("Select resident");
    configureResidentComboBox(residentBox);

    ComboBox<CommunalTask> communalTaskBox = new ComboBox<>(communalTasks);
    communalTaskBox.setPromptText("Select task");
    configureCommunalTaskComboBox(communalTaskBox);

    Button completeBtn = new Button("Complete Selected Task For Resident");
    completeBtn.getStyleClass().add("primary");

    addBtn.setOnAction(e -> {
      try {
        String name = requireNonBlank(nameField.getText(), "Name");
        String desc = requireMinLength(descField.getText(), "Description", 50);
        int points = parseRequiredIntStrict(pointsField.getText(), "Points");
        double hours = parseOptionalDoubleStrict(hoursField.getText(), "Hours", 0.0);

        String freq = freqBox.getValue();
        if (freq == null || freq.trim().isEmpty()) {
          throw new IllegalArgumentException("Frequency is required");
        }

        int spots = parseOptionalIntDefaultStrict(spotsField.getText(), "Spots", 1);

        String type = typeBox.getValue();
        if (type == null || type.trim().isEmpty()) {
          throw new IllegalArgumentException("Type is required");
        }

        cloverville.addCommunalTask(new CommunalTask(name, desc, points, hours, freq, spots, type));
        autosaveAndRefresh();
      } catch (Exception ex) {
        showError("Add task failed", ex.getMessage());
      }
    });

    deleteBtn.setOnAction(e -> {
      CommunalTask selected = table.getSelectionModel().getSelectedItem();
      if (selected == null) {
        showError("Delete task failed", "Select a task first");
        return;
      }
      cloverville.deleteCommunalTask(selected.getName());
      autosaveAndRefresh();
    });

    completeBtn.setOnAction(e -> {
      CommunalTask selectedTask = communalTaskBox.getValue();
      Resident selectedResident = residentBox.getValue();
      if (selectedTask == null || selectedResident == null) {
        showError("Complete task failed", "Select both a task and a resident");
        return;
      }
      try {
        cloverville.completeCommunalTask(selectedResident.getName(), selectedTask.getName());
        autosaveAndRefresh();
      } catch (Exception ex) {
        showError("Complete task failed", ex.getMessage());
      }
    });

    FlowPane form = new FlowPane(12, 8);
    form.getStyleClass().add("clovernet-form");
    form.setPrefWrapLength(920);
    nameField.setPrefColumnCount(16);
    descField.setPrefColumnCount(30);
    pointsField.setPrefColumnCount(10);
    hoursField.setPrefColumnCount(14);
    spotsField.setPrefColumnCount(10);
    form.getChildren().addAll(
      fieldBox("Name", nameField),
      fieldBox("Description", descField),
      fieldBox("Points", pointsField),
      fieldBox("Hours (optional)", hoursField),
      fieldBox("Frequency", freqBox),
      fieldBox("Spots", spotsField),
      fieldBox("Type", typeBox));

    HBox buttons = new HBox(8, addBtn, deleteBtn);
    HBox completeRow = new HBox(8, residentBox, communalTaskBox, completeBtn);

    VBox content = new VBox(10, table, new Separator(), form, buttons, new Separator(), completeRow);
    content.getStyleClass().add("clovernet-content");
    content.setPadding(new Insets(10));

    VBox.setVgrow(table, Priority.ALWAYS);

    Tab tab = new Tab("Communal Tasks");
    tab.setContent(content);
    return tab;
  }

  private Tab makeGreenTasksTab() {
    TableView<GreenTask> table = new TableView<>(greenTasks);
    table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

    TableColumn<GreenTask, String> nameCol = new TableColumn<>("Name");
    nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));

    TableColumn<GreenTask, Integer> pointsCol = new TableColumn<>("Green Points");
    pointsCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleObjectProperty<>(cell.getValue().getPoints()));

    TableColumn<GreenTask, String> descCol = new TableColumn<>("Description");
    descCol.setCellValueFactory(new PropertyValueFactory<>("description"));

    table.getColumns().addAll(nameCol, pointsCol, descCol);

    TextField nameField = new TextField();
    nameField.setPromptText("Action name");

    TextField descField = new TextField();
    descField.setPromptText("Description");

    TextField pointsField = new TextField();
    pointsField.setPromptText("Green points");

    Button addBtn = new Button("Add Green Task");
    Button deleteBtn = new Button("Delete Selected");
    addBtn.getStyleClass().add("primary");
    deleteBtn.getStyleClass().add("danger");

    ComboBox<Resident> residentBox = new ComboBox<>(residents);
    residentBox.setPromptText("Select resident");
    configureResidentComboBox(residentBox);

    ComboBox<GreenTask> greenTaskBox = new ComboBox<>(greenTasks);
    greenTaskBox.setPromptText("Select green task");
    configureGreenTaskComboBox(greenTaskBox);

    Button giveBtn = new Button("Give Green Points");
    giveBtn.getStyleClass().add("primary");

    addBtn.setOnAction(e -> {
      try {
        String name = requireNonBlank(nameField.getText(), "Name");
        String desc = requireNonBlank(descField.getText(), "Description");
        int points = parseRequiredIntStrict(pointsField.getText(), "Green points");

        cloverville.addGreenActionTask(new GreenTask(name, desc, points));
        autosaveAndRefresh();
      } catch (Exception ex) {
        showError("Add green task failed", ex.getMessage());
      }
    });

    deleteBtn.setOnAction(e -> {
      GreenTask selected = table.getSelectionModel().getSelectedItem();
      if (selected == null) {
        showError("Delete green task failed", "Select a green task first");
        return;
      }
      cloverville.deleteGreenTask(selected.getName());
      autosaveAndRefresh();
    });

    giveBtn.setOnAction(e -> {
      Resident selectedResident = residentBox.getValue();
      GreenTask selectedTask = greenTaskBox.getValue();
      if (selectedResident == null || selectedTask == null) {
        showError("Give green points failed", "Select both a resident and a green task");
        return;
      }
      try {
        cloverville.completeGreenTask(selectedResident.getName(), selectedTask.getName());
        autosaveAndRefresh();
      } catch (Exception ex) {
        showError("Give green points failed", ex.getMessage());
      }
    });

    FlowPane form = new FlowPane(12, 8);
    form.getStyleClass().add("clovernet-form");
    form.setPrefWrapLength(920);
    nameField.setPrefColumnCount(18);
    descField.setPrefColumnCount(34);
    pointsField.setPrefColumnCount(10);
    form.getChildren().addAll(
      fieldBox("Name", nameField),
      fieldBox("Description", descField),
      fieldBox("Green points", pointsField));

    HBox buttons = new HBox(8, addBtn, deleteBtn);
    HBox giveRow = new HBox(8, residentBox, greenTaskBox, giveBtn);

    VBox content = new VBox(10, table, new Separator(), form, buttons, new Separator(), giveRow);
    content.getStyleClass().add("clovernet-content");
    content.setPadding(new Insets(10));

    VBox.setVgrow(table, Priority.ALWAYS);

    Tab tab = new Tab("Green Tasks");
    tab.setContent(content);
    return tab;
  }

  private Tab makeTradesTab() {
    TableView<TradeOffers> table = new TableView<>(trades);
    table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

    TableColumn<TradeOffers, String> kindCol = new TableColumn<>("Kind");
    kindCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().getKind()));

    TableColumn<TradeOffers, String> nameCol = new TableColumn<>("Name");
    nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));

    TableColumn<TradeOffers, String> byCol = new TableColumn<>("By");
    byCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().getBy()));

    TableColumn<TradeOffers, Integer> pointsCol = new TableColumn<>("Points");
    pointsCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleObjectProperty<>(cell.getValue().getPoints()));

    TableColumn<TradeOffers, String> stockCol = new TableColumn<>("Stock");
    stockCol.setCellValueFactory(cell -> {
      TradeOffers t = cell.getValue();
      if (t == null) return new javafx.beans.property.SimpleStringProperty("");
      if (!"offer".equalsIgnoreCase(t.getKind())) return new javafx.beans.property.SimpleStringProperty("");
      int stock = t.getStock();
      return new javafx.beans.property.SimpleStringProperty(String.valueOf(stock));
    });

    TableColumn<TradeOffers, String> urgencyCol = new TableColumn<>("Urgency");
    urgencyCol.setCellValueFactory(cell -> {
      TradeOffers t = cell.getValue();
      if (t == null) return new javafx.beans.property.SimpleStringProperty("");
      if (!"request".equalsIgnoreCase(t.getKind())) return new javafx.beans.property.SimpleStringProperty("");
      return new javafx.beans.property.SimpleStringProperty(t.getUrgency());
    });

    TableColumn<TradeOffers, String> typeCol = new TableColumn<>("Type");
    typeCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().getType()));

    table.getColumns().addAll(kindCol, nameCol, byCol, pointsCol, stockCol, urgencyCol, typeCol);

    ChoiceBox<String> kindChoice = new ChoiceBox<>(FXCollections.observableArrayList("offer", "request"));
    kindChoice.getSelectionModel().selectFirst();

    TextField nameField = new TextField();
    nameField.setPromptText("Name");

    ComboBox<Resident> byResidentBox = new ComboBox<>(residents);
    byResidentBox.setPromptText("By (resident)");
    configureResidentComboBox(byResidentBox);

    TextField descField = new TextField();
    descField.setPromptText("Description");

    TextField pointsField = new TextField();
    pointsField.setPromptText("Points");

    TextField stockField = new TextField();
    stockField.setPromptText("Stock (offers only)");

    ComboBox<String> urgencyBox = new ComboBox<>(FXCollections.observableArrayList("low", "medium", "high"));
    urgencyBox.setPromptText("Urgency (requests only)");

    ComboBox<String> typeBox = new ComboBox<>(FXCollections.observableArrayList("goods", "service"));
    typeBox.setPromptText("Type");
    typeBox.getSelectionModel().selectFirst();

    Button addBtn = new Button("Add");
    Button deleteBtn = new Button("Delete Selected");
    addBtn.getStyleClass().add("primary");
    deleteBtn.getStyleClass().add("danger");

    ComboBox<Resident> residentBox = new ComboBox<>(residents);
    residentBox.setPromptText("Select resident");
    configureResidentComboBox(residentBox);

    ComboBox<TradeOffers> tradeBox = new ComboBox<>(trades);
    tradeBox.setPromptText("Select trade");
    configureTradeComboBox(tradeBox);
    Button completeBtn = new Button("Redeem/Complete Selected For Resident");
    completeBtn.getStyleClass().add("primary");

    VBox stockBox = fieldBox("Stock (offers only)", stockField);
    VBox urgencyWrap = fieldBox("Urgency (requests only)", urgencyBox);

    Runnable updateVisibility = () -> {
      String kind = kindChoice.getValue();
      boolean isOffer = "offer".equalsIgnoreCase(kind);
      boolean isRequest = "request".equalsIgnoreCase(kind);

      stockBox.setVisible(isOffer);
      stockBox.setManaged(isOffer);
      if (!isOffer) {
        stockField.clear();
      }

      urgencyWrap.setVisible(isRequest);
      urgencyWrap.setManaged(isRequest);
      if (!isRequest) {
        urgencyBox.getSelectionModel().clearSelection();
      }
    };

    kindChoice.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> updateVisibility.run());

    addBtn.setOnAction(e -> {
      try {
        String kind = requireNonBlank(kindChoice.getValue(), "Kind");
        String name = requireNonBlank(nameField.getText(), "Name");
        Resident byResident = byResidentBox.getValue();
        if (byResident == null) {
          throw new IllegalArgumentException("By is required");
        }
        String by = byResident.getName();
        String desc = requireNonBlank(descField.getText(), "Description");
        int points = parseRequiredIntStrict(pointsField.getText(), "Points");
        String type = requireNonBlank(typeBox.getValue(), "Type");

        TradeOffers t;
        if ("request".equalsIgnoreCase(kind)) {
          String urgency = requireNonBlank(urgencyBox.getValue(), "Urgency");
          t = new TradeOffers(name, by, desc, points, urgency, type);
        } else {
          int stock = parseRequiredIntStrict(stockField.getText(), "Stock");
          t = new TradeOffers(name, by, desc, points, stock, type);
        }

        cloverville.addTradeOffer(t);
        autosaveAndRefresh();
      } catch (Exception ex) {
        showError("Add trade failed", ex.getMessage());
      }
    });

    deleteBtn.setOnAction(e -> {
      TradeOffers selected = table.getSelectionModel().getSelectedItem();
      if (selected == null) {
        showError("Delete trade failed", "Select a trade first");
        return;
      }
      cloverville.deleteTradeOffer(selected.getName());
      autosaveAndRefresh();
    });

    completeBtn.setOnAction(e -> {
      TradeOffers selectedTrade = tradeBox.getValue();
      Resident selectedResident = residentBox.getValue();
      if (selectedTrade == null || selectedResident == null) {
        showError("Complete trade failed", "Select both a trade and a resident");
        return;
      }
      try {
        cloverville.completeTradeOffer(selectedResident.getName(), selectedTrade.getName());
        autosaveAndRefresh();
      } catch (Exception ex) {
        showError("Complete trade failed", ex.getMessage());
      }
    });

    FlowPane form = new FlowPane(12, 8);
    form.getStyleClass().add("clovernet-form");
    form.setPrefWrapLength(920);
    nameField.setPrefColumnCount(18);
    descField.setPrefColumnCount(30);
    pointsField.setPrefColumnCount(10);
    stockField.setPrefColumnCount(10);
    form.getChildren().addAll(
      fieldBox("Kind", kindChoice),
      fieldBox("Name", nameField),
      fieldBox("By", byResidentBox),
      fieldBox("Description", descField),
      fieldBox("Points", pointsField),
      stockBox,
      urgencyWrap,
      fieldBox("Type", typeBox));

    HBox buttons = new HBox(8, addBtn, deleteBtn);
    HBox completeRow = new HBox(8, residentBox, tradeBox, completeBtn);

    VBox content = new VBox(10, table, new Separator(), form, buttons, new Separator(), completeRow);
    content.getStyleClass().add("clovernet-content");
    content.setPadding(new Insets(10));

    VBox.setVgrow(table, Priority.ALWAYS);

    updateVisibility.run();

    Tab tab = new Tab("Trades");
    tab.setContent(content);
    return tab;
  }

  private Tab makeMilestonesTab() {
    TableView<Milestone> table = new TableView<>(milestones);
    table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

    TableColumn<Milestone, String> nameCol = new TableColumn<>("Name");
    nameCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().getName()));

    TableColumn<Milestone, Integer> pointsCol = new TableColumn<>("Points");
    pointsCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleObjectProperty<>(cell.getValue().getThreshold()));

    TableColumn<Milestone, String> descCol = new TableColumn<>("Description");
    descCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(cell.getValue().getRewardDescription()));

    TableColumn<Milestone, Boolean> completedCol = new TableColumn<>("Completed");
    completedCol.setCellValueFactory(cell -> new javafx.beans.property.SimpleObjectProperty<>(cell.getValue().getIsCompleted()));

    table.getColumns().addAll(nameCol, pointsCol, descCol, completedCol);

    TextField nameField = new TextField();
    nameField.setPromptText("Milestone name");

    TextField descField = new TextField();
    descField.setPromptText("Description");

    TextField pointsField = new TextField();
    pointsField.setPromptText("Points threshold");

    Button addBtn = new Button("Add Milestone");
    Button removeBtn = new Button("Remove Selected");
    Button resetBtn = new Button("Reset Milestones + Green Points");
    addBtn.getStyleClass().add("primary");
    removeBtn.getStyleClass().add("danger");
    resetBtn.getStyleClass().add("danger");

    addBtn.setOnAction(e -> {
      try {
        String name = requireNonBlank(nameField.getText(), "Name");
        String desc = requireNonBlank(descField.getText(), "Description");
        int points = parseRequiredIntStrict(pointsField.getText(), "Points");
        if (points <= 0) {
          throw new IllegalArgumentException("Points must be greater than 0");
        }
        cloverville.getCommunalPoints().addMilestone(new Milestone(name, desc, points));
        autosaveAndRefresh();

        nameField.clear();
        descField.clear();
        pointsField.clear();
      } catch (Exception ex) {
        showError("Add milestone failed", ex.getMessage());
      }
    });

    removeBtn.setOnAction(e -> {
      Milestone selected = table.getSelectionModel().getSelectedItem();
      if (selected == null) {
        showError("Remove milestone failed", "Select a milestone first");
        return;
      }
      try {
        cloverville.getCommunalPoints().removeMilestone(selected);
        autosaveAndRefresh();
      } catch (Exception ex) {
        showError("Remove milestone failed", ex.getMessage());
      }
    });

    resetBtn.setOnAction(e -> {
      try {
        int currentPoints = cloverville.getCommunalPoints().getTotalPoints();
        int highestThreshold = 0;
        for (Milestone m : cloverville.getCommunalPoints().getMilestones()) {
          if (m != null && m.getThreshold() > highestThreshold) {
            highestThreshold = m.getThreshold();
          }
        }

        if (highestThreshold > 0 && currentPoints < highestThreshold) {
          boolean confirmed = confirm(
              "Confirm reset",
              "The highest milestone (" + highestThreshold + " points) has not been reached yet.\n\nAre you sure you want to reset all milestones and all residents' green points?");
          if (!confirmed) return;
        }

        cloverville.resetMilestonesAndGreenPoints();
        autosaveAndRefresh();
      } catch (Exception ex) {
        showError("Reset failed", ex.getMessage());
      }
    });

    FlowPane form = new FlowPane(12, 8);
    form.getStyleClass().add("clovernet-form");
    form.setPrefWrapLength(920);
    nameField.setPrefColumnCount(18);
    descField.setPrefColumnCount(34);
    pointsField.setPrefColumnCount(12);
    form.getChildren().addAll(
      fieldBox("Name", nameField),
      fieldBox("Description", descField),
      fieldBox("Points", pointsField));

    HBox buttons = new HBox(8, addBtn, removeBtn, resetBtn);

    VBox content = new VBox(10, table, new Separator(), form, buttons);
    content.getStyleClass().add("clovernet-content");
    content.setPadding(new Insets(10));

    VBox.setVgrow(table, Priority.ALWAYS);

    Tab tab = new Tab("Milestones");
    tab.setContent(content);
    return tab;
  }

  private boolean confirm(String title, String message) {
    Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
    alert.setTitle(title);
    alert.setHeaderText(title);
    alert.setContentText(message == null ? "" : message);
    ButtonType yes = new ButtonType("Yes", ButtonBar.ButtonData.YES);
    ButtonType no = new ButtonType("No", ButtonBar.ButtonData.NO);
    alert.getButtonTypes().setAll(yes, no);
    return alert.showAndWait().orElse(no) == yes;
  }

  private VBox fieldBox(String labelText, Control control) {
    Label label = new Label(labelText);
    VBox box = new VBox(4, label, control);
    box.getStyleClass().add("field-box");
    return box;
  }

  private void showError(String title, String message) {
    Alert alert = new Alert(Alert.AlertType.ERROR);
    alert.setTitle(title);
    alert.setHeaderText(title);
    alert.setContentText(message == null ? "" : message);
    alert.showAndWait();
  }

  private int parseInt(String text, int fallback) {
    try {
      return Integer.parseInt(text == null ? "" : text.trim());
    } catch (Exception e) {
      return fallback;
    }
  }

  private double parseDouble(String text, double fallback) {
    try {
      return Double.parseDouble(text == null ? "" : text.trim());
    } catch (Exception e) {
      return fallback;
    }
  }

  private String requireNonBlank(String text, String fieldLabel) {
    String label = fieldLabel == null ? "Field" : fieldLabel;
    if (text == null) throw new IllegalArgumentException(label + " is required");
    String s = text.trim();
    if (s.isEmpty()) throw new IllegalArgumentException(label + " is required");
    return s;
  }

  private String requireMinLength(String text, String fieldLabel, int minChars) {
    String label = fieldLabel == null ? "Field" : fieldLabel;
    String s = requireNonBlank(text, label);
    if (s.length() < minChars) {
      throw new IllegalArgumentException(label + " must be at least " + minChars + " characters");
    }
    return s;
  }

  private int parseRequiredIntStrict(String text, String fieldLabel) {
    String label = fieldLabel == null ? "Number" : fieldLabel;
    String s = requireNonBlank(text, label);
    try {
      return Integer.parseInt(s);
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException(label + " must be a number");
    }
  }

  private int parseOptionalIntDefaultStrict(String text, String fieldLabel, int defaultValue) {
    String label = fieldLabel == null ? "Number" : fieldLabel;
    if (text == null) return defaultValue;
    String s = text.trim();
    if (s.isEmpty()) return defaultValue;
    try {
      return Integer.parseInt(s);
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException(label + " must be a number");
    }
  }

  private double parseOptionalDoubleStrict(String text, String fieldLabel, double defaultValue) {
    String label = fieldLabel == null ? "Number" : fieldLabel;
    if (text == null) return defaultValue;
    String s = text.trim();
    if (s.isEmpty()) return defaultValue;
    try {
      return Double.parseDouble(s);
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException(label + " must be a number");
    }
  }

  private void configureResidentComboBox(ComboBox<Resident> comboBox) {
    comboBox.setConverter(new StringConverter<Resident>() {
      @Override
      public String toString(Resident resident) {
        return resident == null ? "" : resident.getName();
      }

      @Override
      public Resident fromString(String string) {
        return null;
      }
    });

    comboBox.setCellFactory(lv -> new ListCell<Resident>() {
      @Override
      protected void updateItem(Resident item, boolean empty) {
        super.updateItem(item, empty);
        setText(empty || item == null ? "" : item.getName());
      }
    });

    comboBox.setButtonCell(new ListCell<Resident>() {
      @Override
      protected void updateItem(Resident item, boolean empty) {
        super.updateItem(item, empty);
        setText(empty || item == null ? "" : item.getName());
      }
    });
  }

  private void configureGreenTaskComboBox(ComboBox<GreenTask> comboBox) {
    comboBox.setConverter(new StringConverter<GreenTask>() {
      @Override
      public String toString(GreenTask task) {
        return task == null ? "" : task.getName();
      }

      @Override
      public GreenTask fromString(String string) {
        return null;
      }
    });

    comboBox.setCellFactory(lv -> new ListCell<GreenTask>() {
      @Override
      protected void updateItem(GreenTask item, boolean empty) {
        super.updateItem(item, empty);
        setText(empty || item == null ? "" : item.getName());
      }
    });

    comboBox.setButtonCell(new ListCell<GreenTask>() {
      @Override
      protected void updateItem(GreenTask item, boolean empty) {
        super.updateItem(item, empty);
        setText(empty || item == null ? "" : item.getName());
      }
    });
  }

  private void configureCommunalTaskComboBox(ComboBox<CommunalTask> comboBox) {
    comboBox.setConverter(new StringConverter<CommunalTask>() {
      @Override
      public String toString(CommunalTask task) {
        return task == null ? "" : task.getName();
      }

      @Override
      public CommunalTask fromString(String string) {
        return null;
      }
    });

    comboBox.setCellFactory(lv -> new ListCell<CommunalTask>() {
      @Override
      protected void updateItem(CommunalTask item, boolean empty) {
        super.updateItem(item, empty);
        setText(empty || item == null ? "" : item.getName());
      }
    });

    comboBox.setButtonCell(new ListCell<CommunalTask>() {
      @Override
      protected void updateItem(CommunalTask item, boolean empty) {
        super.updateItem(item, empty);
        setText(empty || item == null ? "" : item.getName());
      }
    });
  }

  private void configureTradeComboBox(ComboBox<TradeOffers> comboBox) {
    comboBox.setConverter(new StringConverter<TradeOffers>() {
      @Override
      public String toString(TradeOffers trade) {
        if (trade == null) return "";
        String kind = trade.getKind() == null ? "" : trade.getKind();
        String name = trade.getName() == null ? "" : trade.getName();
        if (kind.trim().isEmpty()) return name;
        return kind + ": " + name;
      }

      @Override
      public TradeOffers fromString(String string) {
        return null;
      }
    });

    comboBox.setCellFactory(lv -> new ListCell<TradeOffers>() {
      @Override
      protected void updateItem(TradeOffers item, boolean empty) {
        super.updateItem(item, empty);
        if (empty || item == null) {
          setText("");
          return;
        }
        String kind = item.getKind() == null ? "" : item.getKind();
        String name = item.getName() == null ? "" : item.getName();
        setText(kind.trim().isEmpty() ? name : (kind + ": " + name));
      }
    });

    comboBox.setButtonCell(new ListCell<TradeOffers>() {
      @Override
      protected void updateItem(TradeOffers item, boolean empty) {
        super.updateItem(item, empty);
        if (empty || item == null) {
          setText("");
          return;
        }
        String kind = item.getKind() == null ? "" : item.getKind();
        String name = item.getName() == null ? "" : item.getName();
        setText(kind.trim().isEmpty() ? name : (kind + ": " + name));
      }
    });
  }
}
