package com.example.taskuniv.ui;

import com.example.taskuniv.model.Task;
import com.example.taskuniv.model.TaskDetails;
import com.example.taskuniv.service.TaskService;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class MainController {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm");

    @FXML private TableView<Task> allTasksTable;
    @FXML private TableColumn<Task, String> allDescriptionColumn;
    @FXML private TableColumn<Task, String> allDueColumn;
    @FXML private TableColumn<Task, String> allPriorityColumn;
    @FXML private TableColumn<Task, Void> allActionsColumn;

    @FXML private TableView<Task> overdueTasksTable;
    @FXML private TableColumn<Task, String> overdueDescriptionColumn;
    @FXML private TableColumn<Task, String> overdueDueColumn;
    @FXML private TableColumn<Task, String> overduePriorityColumn;
    @FXML private TableColumn<Task, Void> overdueActionsColumn;

    @FXML private TableView<Task> completedTasksTable;
    @FXML private TableColumn<Task, String> completedDescriptionColumn;
    @FXML private TableColumn<Task, String> completedDueColumn;
    @FXML private TableColumn<Task, String> completedPriorityColumn;
    @FXML private TableColumn<Task, String> completedAtColumn;
    @FXML private TableColumn<Task, Void> completedActionsColumn;

    private TaskService taskService;

    @FXML
    private void initialize() {
        allTasksTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        overdueTasksTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        completedTasksTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        configureColumns(allDescriptionColumn, allDueColumn, allPriorityColumn);
        configureColumns(overdueDescriptionColumn, overdueDueColumn, overduePriorityColumn);
        configureColumns(completedDescriptionColumn, completedDueColumn, completedPriorityColumn);
        completedAtColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(format(cell.getValue().completedAt())));
        configureActionColumn(allActionsColumn, false);
        configureActionColumn(overdueActionsColumn, false);
        configureActionColumn(completedActionsColumn, true);
        configureDoubleClick(allTasksTable);
        configureDoubleClick(overdueTasksTable);
        configureDoubleClick(completedTasksTable);
    }

    public void setTaskService(TaskService taskService) {
        this.taskService = taskService;
        refreshTables();
    }

    @FXML
    private void onAddTask() {
        showTaskDialog(null);
    }

    private void configureColumns(TableColumn<Task, String> description, TableColumn<Task, String> due,
                                  TableColumn<Task, String> priority) {
        description.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().description()));
        due.setCellValueFactory(cell -> new ReadOnlyStringWrapper(format(cell.getValue().dueAt())));
        priority.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().priority().getLabel()));
    }

    private void configureActionColumn(TableColumn<Task, Void> column, boolean completedTab) {
        column.setCellFactory(ignored -> new TableCell<>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                    return;
                }
                Task task = getTableView().getItems().get(getIndex());
                HBox actions = new HBox(4);
                actions.getStyleClass().add("row-actions");
                if (completedTab) {
                    actions.getChildren().add(actionButton("↶", "Вернуть в работу", "action-button", () -> reopen(task)));
                } else {
                    actions.getChildren().add(actionButton("✓", "Отметить выполненной", "action-button complete-action", () -> complete(task)));
                }
                actions.getChildren().add(actionButton("✎", "Изменить", "action-button", () -> showTaskDialog(task)));
                actions.getChildren().add(actionButton("🗑", "Удалить", "action-button delete-action", () -> confirmDelete(task)));
                setGraphic(actions);
            }
        });
    }

    private Button actionButton(String symbol, String accessibleName, String style, Runnable action) {
        Button button = new Button(symbol);
        button.setTooltip(new Tooltip(accessibleName));
        button.setAccessibleText(accessibleName);
        button.getStyleClass().addAll(style.split(" "));
        button.setOnAction(event -> action.run());
        return button;
    }

    private void configureDoubleClick(TableView<Task> table) {
        table.setRowFactory(ignored -> {
            TableRow<Task> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    showTaskDialog(row.getItem());
                }
            });
            return row;
        });
    }

    private void refreshTables() {
        if (taskService == null) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        allTasksTable.setItems(FXCollections.observableArrayList(taskService.getCurrentTasks(now)));
        overdueTasksTable.setItems(FXCollections.observableArrayList(taskService.getOverdueTasks(now)));
        completedTasksTable.setItems(FXCollections.observableArrayList(taskService.getCompletedTasks()));
    }

    private void showTaskDialog(Task existing) {
        Optional<TaskDetails> details = TaskDialogController.show((Stage) allTasksTable.getScene().getWindow(), existing);
        if (details.isEmpty()) {
            return;
        }
        try {
            if (existing == null) {
                taskService.add(details.get());
            } else {
                taskService.update(existing.id(), details.get());
            }
            refreshTables();
        } catch (IOException | RuntimeException exception) {
            showError("Не удалось сохранить задачу.", exception);
        }
    }

    private void complete(Task task) {
        runMutation(() -> taskService.markCompleted(task.id(), LocalDateTime.now()));
    }

    private void reopen(Task task) {
        runMutation(() -> taskService.reopen(task.id()));
    }

    private void confirmDelete(Task task) {
        Alert dialog = new Alert(Alert.AlertType.CONFIRMATION);
        dialog.initOwner(allTasksTable.getScene().getWindow());
        dialog.setTitle("Удаление задачи");
        dialog.setHeaderText(null);
        dialog.setContentText("Удалить задачу?");
        dialog.getButtonTypes().setAll(new ButtonType("Да"), new ButtonType("Нет"));
        Optional<ButtonType> answer = dialog.showAndWait();
        if (answer.isPresent() && "Да".equals(answer.get().getText())) {
            runMutation(() -> taskService.delete(task.id()));
        }
    }

    private void runMutation(IoAction action) {
        try {
            action.run();
            refreshTables();
        } catch (IOException | RuntimeException exception) {
            showError("Не удалось сохранить изменения.", exception);
        }
    }

    private void showError(String title, Exception exception) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(allTasksTable.getScene().getWindow());
        alert.setTitle("Планировщик задач");
        alert.setHeaderText(title);
        alert.setContentText(exception.getMessage() == null ? "Проверьте доступ к файлу задач." : exception.getMessage());
        alert.showAndWait();
    }

    private String format(LocalDateTime dateTime) {
        return dateTime == null ? "—" : DATE_FORMAT.format(dateTime);
    }

    @FunctionalInterface
    private interface IoAction {
        void run() throws IOException;
    }
}
