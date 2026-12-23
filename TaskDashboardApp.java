package com.example.academictaskandresearchtracker;

import java.io.FileNotFoundException;
import java.time.LocalDate;
import java.util.List;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Runs the Task Dashboard on its own. Loads tasks from tasks.txt at start
 * and saves them when the window closes. When the group's MainApp is ready,
 * it does the same thing with: root.setCenter(new TaskDashboardView(taskManager, courses).getRoot());
 */
public class TaskDashboardApp extends Application {

    private TaskManager taskManager = new TaskManager();
    private FileHandler fileHandler = new FileHandler("tasks.txt", "courses.txt");
    private List<Course> courses;

    @Override
    public void start(Stage stage) {
        courses = fileHandler.loadCourses();
        if (courses.isEmpty()) {
            courses = List.of(
                    new Course("BICS1304", "Object-Oriented Programming", 3, CourseStatus.CURRENT),
                    new Course("BICS1301", "Discrete Structures", 3, CourseStatus.CURRENT));
        }

        taskManager.setTasks(fileHandler.loadTasks(courses));
        if (taskManager.getTasks().isEmpty()) {
            addSampleTasks();
        }

        TaskDashboardView dashboard = new TaskDashboardView(taskManager, courses);

        stage.setScene(new Scene(dashboard.getRoot(), 1150, 650));
        stage.setTitle("Academic Task & Research Tracker - Task Dashboard");
        stage.setOnCloseRequest(e -> save());
        stage.show();
    }

    private void addSampleTasks() {
        Course oop = courses.get(0);
        LocalDate today = LocalDate.now();
        taskManager.addTask(new Assignment("Practical Demo 2", "JavaFX GUI", today.plusDays(2),
                Priority.HIGH, oop, 10, true));
        taskManager.addTask(new Quiz("Quiz 3", "Interfaces", today.plusDays(9),
                Priority.MEDIUM, oop, 20, 30));
        taskManager.addTask(new ResearchPaper("Agile learning essay", "", today.plusDays(25),
                Priority.LOW, null, 3000, "APA", ""));
        taskManager.addTask(new ResearchProject("RA application", "", today.minusDays(3),
                Priority.HIGH, null, "IoT sensors", "Dr. Aziz"));
    }

    private void save() {
        try {
            fileHandler.saveCourses(courses);
            fileHandler.saveTasks(taskManager.getTasks());
        } catch (FileNotFoundException e) {
            System.out.println("Could not save: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
