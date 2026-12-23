package com.example.academictaskandresearchtracker;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;

/**
 * The Task Dashboard screen: summary cards on top, all tasks in a table,
 * and a form on the right to add or update a task.
 * Every button calls one TaskManager / Task method, then refresh() redraws the screen.
 */
public class TaskDashboardView {

    private static final String[] TYPES = {"Quiz", "Assignment", "Research Project", "Research Paper"};

    // shared logic objects, passed in (not created here) so every screen sees the same data
    private TaskManager taskManager;
    private List<Course> courses;

    private BorderPane root = new BorderPane();

    // summary cards
    private Label totalLabel = new Label();
    private Label overdueLabel = new Label();
    private Label weekLabel = new Label();
    private Label doneLabel = new Label();

    // table
    private TableView<Task> table = new TableView<>();

    // common form fields
    private ComboBox<String> typeBox = new ComboBox<>();
    private TextField titleField = new TextField();
    private TextArea descArea = new TextArea();
    private DatePicker datePicker = new DatePicker();
    private ComboBox<Priority> priorityBox = new ComboBox<>();
    private ComboBox<Course> courseBox = new ComboBox<>();
    private VBox extraFields = new VBox(6);      // changes with the task type
    private Label messageLabel = new Label();

    // type-specific fields
    private TextField marksField = new TextField();        // Quiz
    private TextField durationField = new TextField();     // Quiz
    private TextField weightField = new TextField();       // Assignment
    private CheckBox groupCheck = new CheckBox("Group work");
    private TextField topicField = new TextField();        // Research Project
    private TextField supervisorField = new TextField();
    private TextField wordsField = new TextField();        // Research Paper
    private ComboBox<String> styleBox = new ComboBox<>();
    private TextField journalField = new TextField();

    public TaskDashboardView(TaskManager taskManager, List<Course> courses) {
        this.taskManager = taskManager;
        this.courses = courses;

        root.setPadding(new Insets(12));
        root.setTop(buildSummary());
        root.setCenter(buildTable());
        root.setRight(buildForm());
        root.setBottom(buildBottomButtons());

        refresh();
    }

    public Parent getRoot() {
        return root;
    }

    // ================= layout =================

    private HBox buildSummary() {
        overdueLabel.setStyle("-fx-text-fill: #c0392b;");   // red, set before card() adds the size
        HBox box = new HBox(12,
                card("Total tasks", totalLabel),
                card("Overdue", overdueLabel),
                card("Due in 7 days", weekLabel),
                card("Completed", doneLabel));
        box.setPadding(new Insets(0, 0, 12, 0));
        return box;
    }

    private VBox card(String title, Label value) {
        value.setStyle(value.getStyle() + "-fx-font-size: 22px; -fx-font-weight: bold;");
        VBox card = new VBox(2, new Label(title), value);
        card.setPadding(new Insets(8, 16, 8, 16));
        card.setStyle("-fx-border-color: #cccccc; -fx-border-radius: 6; -fx-background-radius: 6;"
                + "-fx-background-color: #fafafa;");
        card.setMinWidth(140);
        return card;
    }

    private TableView<Task> buildTable() {
        TableColumn<Task, String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(c -> new SimpleStringProperty(typeName(c.getValue())));

        TableColumn<Task, String> titleCol = new TableColumn<>("Title");
        titleCol.setCellValueFactory(new PropertyValueFactory<>("title"));        // getTitle()

        TableColumn<Task, LocalDate> dueCol = new TableColumn<>("Due date");
        dueCol.setCellValueFactory(new PropertyValueFactory<>("dueDate"));        // getDueDate()

        TableColumn<Task, Priority> prioCol = new TableColumn<>("Priority");
        prioCol.setCellValueFactory(new PropertyValueFactory<>("priority"));

        TableColumn<Task, Status> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));

        TableColumn<Task, String> courseCol = new TableColumn<>("Course");
        courseCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getCourse() == null ? "" : c.getValue().getCourse().getCourseCode()));

        TableColumn<Task, String> detailCol = new TableColumn<>("Details");
        detailCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDetails())); // polymorphism
        detailCol.setPrefWidth(260);

        table.getColumns().addAll(typeCol, titleCol, dueCol, prioCol, statusCol, courseCol, detailCol);

        // the table must stay in the same order as TaskManager's list,
        // because editTask/deleteTask use the row index
        for (TableColumn<Task, ?> col : table.getColumns()) {
            col.setSortable(false);
        }

        // tint overdue rows red
        table.setRowFactory(tv -> new TableRow<Task>() {
            @Override
            protected void updateItem(Task task, boolean empty) {
                super.updateItem(task, empty);
                if (task != null && !empty && task.isOverdue()) {
                    setStyle("-fx-background-color: #fde2e1;");
                } else {
                    setStyle("");
                }
            }
        });

        table.setPlaceholder(new Label("No tasks yet. Add one with the form on the right."));

        // clicking a row copies that task into the form
        table.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldTask, newTask) -> {
                    if (newTask != null) fillForm(newTask);
                });

        return table;
    }

    private ScrollPane buildForm() {
        typeBox.getItems().addAll(TYPES);
        typeBox.setValue("Quiz");
        typeBox.setOnAction(e -> showExtraFields(typeBox.getValue()));

        priorityBox.getItems().addAll(Priority.values());
        priorityBox.setValue(Priority.MEDIUM);

        courseBox.getItems().addAll(courses);
        courseBox.setPromptText("(optional)");

        styleBox.getItems().addAll("APA", "IEEE", "Harvard", "MLA");
        styleBox.setValue("APA");

        descArea.setPrefRowCount(2);
        descArea.setWrapText(true);
        datePicker.setValue(LocalDate.now().plusDays(7));

        Button addBtn = new Button("Add");
        Button updateBtn = new Button("Update");
        Button clearBtn = new Button("Clear");
        addBtn.setDefaultButton(true);
        addBtn.setOnAction(e -> addTask());
        updateBtn.setOnAction(e -> updateTask());
        clearBtn.setOnAction(e -> clearForm());

        messageLabel.setWrapText(true);
        messageLabel.setMaxWidth(240);

        VBox form = new VBox(6,
                bold("Add / edit a task"),
                new Label("Type"), typeBox,
                new Label("Title"), titleField,
                new Label("Description"), descArea,
                new Label("Due date"), datePicker,
                new Label("Priority"), priorityBox,
                new Label("Course"), courseBox,
                extraFields,
                new HBox(8, addBtn, updateBtn, clearBtn),
                messageLabel);
        form.setPadding(new Insets(0, 0, 0, 12));
        form.setPrefWidth(260);

        showExtraFields("Quiz");

        ScrollPane scroll = new ScrollPane(form);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: transparent;");
        return scroll;
    }

    private HBox buildBottomButtons() {
        Button deleteBtn = new Button("Delete");
        Button doneBtn = new Button("Mark Done");
        Button sortBtn = new Button("Sort by due date");

        deleteBtn.setOnAction(e -> deleteTask());
        doneBtn.setOnAction(e -> markDone());
        sortBtn.setOnAction(e -> {
            taskManager.sortByDueDate();
            refresh();
            showInfo("Sorted by due date.");
        });

        HBox box = new HBox(8, deleteBtn, doneBtn, sortBtn);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setPadding(new Insets(10, 0, 0, 0));
        return box;
    }

    /** Shows only the fields that belong to the chosen task type. */
    private void showExtraFields(String type) {
        extraFields.getChildren().clear();
        switch (type) {
            case "Quiz":
                extraFields.getChildren().addAll(
                        new Label("Total marks"), marksField,
                        new Label("Duration (minutes)"), durationField);
                break;
            case "Assignment":
                extraFields.getChildren().addAll(
                        new Label("Weightage (%)"), weightField, groupCheck);
                break;
            case "Research Project":
                extraFields.getChildren().addAll(
                        new Label("Research topic"), topicField,
                        new Label("Supervisor"), supervisorField);
                break;
            case "Research Paper":
                extraFields.getChildren().addAll(
                        new Label("Target word count"), wordsField,
                        new Label("Citation style"), styleBox,
                        new Label("Target journal"), journalField);
                break;
        }
    }

    // ================= button actions =================

    private void addTask() {
        try {
            Task task = buildTaskFromForm();
            taskManager.addTask(task);
            refresh();
            clearForm();
            showInfo("Added \"" + task.getTitle() + "\".");
        } catch (IllegalArgumentException | NullPointerException ex) {
            showError(ex.getMessage());
        }
    }

    private void updateTask() {
        int index = table.getSelectionModel().getSelectedIndex();
        if (index < 0) {
            showError("Select a task in the table first.");
            return;
        }
        Task task = taskManager.getTasks().get(index);
        try {
            // shared fields (setters validate the input)
            task.setTitle(titleField.getText());
            task.setDescription(descArea.getText());
            task.setDueDate(datePicker.getValue());
            task.setPriority(priorityBox.getValue());
            task.setCourse(courseBox.getValue());

            // subclass fields
            if (task instanceof Quiz) {
                Quiz q = (Quiz) task;
                q.setTotalMarks(readInt(marksField, "Total marks"));
                q.setDurationMinutes(readInt(durationField, "Duration"));
            } else if (task instanceof Assignment) {
                Assignment a = (Assignment) task;
                a.setWeightage(readDouble(weightField, "Weightage"));
                a.setGroupWork(groupCheck.isSelected());
            } else if (task instanceof ResearchProject) {
                ResearchProject p = (ResearchProject) task;
                p.setResearchTopic(topicField.getText());
                p.setSupervisor(supervisorField.getText());
            } else if (task instanceof ResearchPaper) {
                ResearchPaper p = (ResearchPaper) task;
                p.setTargetWordCount(readInt(wordsField, "Target word count"));
                p.setCitationStyle(styleBox.getValue());
                p.setTargetJournal(journalField.getText());
            }

            taskManager.editTask(index, task);
            refresh();
            table.getSelectionModel().select(index);
            showInfo("Updated \"" + task.getTitle() + "\".");
        } catch (IllegalArgumentException | NullPointerException ex) {
            showError(ex.getMessage());
        }
    }

    private void deleteTask() {
        int index = table.getSelectionModel().getSelectedIndex();
        if (index < 0) {
            showError("Select a task to delete.");
            return;
        }
        Task task = taskManager.getTasks().get(index);
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete \"" + task.getTitle() + "\"?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        Optional<ButtonType> answer = confirm.showAndWait();
        if (answer.isPresent() && answer.get() == ButtonType.YES) {
            taskManager.deleteTask(index);
            refresh();
            clearForm();
            showInfo("Deleted \"" + task.getTitle() + "\".");
        }
    }

    private void markDone() {
        Task task = table.getSelectionModel().getSelectedItem();
        if (task == null) {
            showError("Select a task to mark as done.");
            return;
        }
        task.markComplete();
        refresh();
        showInfo("\"" + task.getTitle() + "\" marked as done.");
    }

    // ================= helpers =================

    /** Creates the right subclass from the form (inheritance: all of them are a Task). */
    private Task buildTaskFromForm() {
        String title = titleField.getText();
        String desc = descArea.getText();
        LocalDate due = datePicker.getValue();
        Priority priority = priorityBox.getValue();
        Course course = courseBox.getValue();

        if (due == null) {
            throw new IllegalArgumentException("Pick a due date.");
        }

        switch (typeBox.getValue()) {
            case "Quiz":
                return new Quiz(title, desc, due, priority, course,
                        readInt(marksField, "Total marks"), readInt(durationField, "Duration"));
            case "Assignment":
                return new Assignment(title, desc, due, priority, course,
                        readDouble(weightField, "Weightage"), groupCheck.isSelected());
            case "Research Project":
                return new ResearchProject(title, desc, due, priority, course,
                        topicField.getText(), supervisorField.getText());
            default:
                return new ResearchPaper(title, desc, due, priority, course,
                        readInt(wordsField, "Target word count"), styleBox.getValue(),
                        journalField.getText());
        }
    }

    /** Copies the selected task into the form so it can be edited. */
    private void fillForm(Task task) {
        typeBox.setValue(typeName(task));
        typeBox.setDisable(true);              // a task can't change type once created
        showExtraFields(typeName(task));

        titleField.setText(task.getTitle());
        descArea.setText(task.getDescription());
        datePicker.setValue(task.getDueDate());
        priorityBox.setValue(task.getPriority());
        courseBox.setValue(task.getCourse());

        if (task instanceof Quiz) {
            Quiz q = (Quiz) task;
            marksField.setText(String.valueOf(q.getTotalMarks()));
            durationField.setText(String.valueOf(q.getDurationMinutes()));
        } else if (task instanceof Assignment) {
            Assignment a = (Assignment) task;
            weightField.setText(String.valueOf(a.getWeightage()));
            groupCheck.setSelected(a.isGroupWork());
        } else if (task instanceof ResearchProject) {
            ResearchProject p = (ResearchProject) task;
            topicField.setText(p.getResearchTopic());
            supervisorField.setText(p.getSupervisor());
        } else if (task instanceof ResearchPaper) {
            ResearchPaper p = (ResearchPaper) task;
            wordsField.setText(String.valueOf(p.getTargetWordCount()));
            styleBox.setValue(p.getCitationStyle());
            journalField.setText(p.getTargetJournal());
        }
        messageLabel.setText("");
    }

    private void clearForm() {
        table.getSelectionModel().clearSelection();
        typeBox.setDisable(false);
        titleField.clear();
        descArea.clear();
        datePicker.setValue(LocalDate.now().plusDays(7));
        priorityBox.setValue(Priority.MEDIUM);
        courseBox.setValue(null);
        marksField.clear();
        durationField.clear();
        weightField.clear();
        groupCheck.setSelected(false);
        topicField.clear();
        supervisorField.clear();
        wordsField.clear();
        styleBox.setValue("APA");
        journalField.clear();
    }

    /** Redraws the table and recounts the summary cards from TaskManager. */
    private void refresh() {
        List<Task> tasks = taskManager.getTasks();
        table.getItems().setAll(tasks);
        table.refresh();                       // re-checks overdue colours and status

        int overdue = 0, dueSoon = 0, done = 0;
        LocalDate today = LocalDate.now();
        for (Task t : tasks) {
            if (t.getStatus() == Status.DONE) {
                done++;
            } else if (t.isOverdue()) {
                overdue++;
            } else if (!t.getDueDate().isAfter(today.plusDays(7))) {
                dueSoon++;
            }
        }
        totalLabel.setText(String.valueOf(tasks.size()));
        overdueLabel.setText(String.valueOf(overdue));
        weekLabel.setText(String.valueOf(dueSoon));
        doneLabel.setText(String.valueOf(done));
    }

    private static String typeName(Task task) {
        if (task instanceof Quiz) return "Quiz";
        if (task instanceof Assignment) return "Assignment";
        if (task instanceof ResearchProject) return "Research Project";
        return "Research Paper";
    }

    private static int readInt(TextField field, String name) {
        try {
            return Integer.parseInt(field.getText().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(name + " must be a whole number.");
        }
    }

    private static double readDouble(TextField field, String name) {
        try {
            return Double.parseDouble(field.getText().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(name + " must be a number.");
        }
    }

    private static Label bold(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        return l;
    }

    private void showError(String text) {
        messageLabel.setStyle("-fx-text-fill: #c0392b;");
        messageLabel.setText(text);
    }

    private void showInfo(String text) {
        messageLabel.setStyle("-fx-text-fill: #1e8449;");
        messageLabel.setText(text);
    }
}