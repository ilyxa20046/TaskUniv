package com.example.taskuniv.ui;

import com.example.taskuniv.model.Task;
import com.example.taskuniv.model.TaskDetails;
import com.example.taskuniv.model.TaskPriority;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import java.util.Optional;

public class TaskDialogController {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    @FXML private Label titleLabel;
    @FXML private TextField descriptionField;
    @FXML private DatePicker dueDatePicker;
    @FXML private TextField dueTimeField;
    @FXML private ComboBox<TaskPriority> priorityBox;
    @FXML private TextArea noteArea;
    @FXML private Label errorLabel;

    private Stage dialogStage;
    private TaskDetails result;

    public static Optional<TaskDetails> show(Window owner, Task task) {
        try {
            FXMLLoader loader = new FXMLLoader(TaskDialogController.class.getResource("task-dialog.fxml"));
            Parent content = loader.load();
            TaskDialogController controller = loader.getController();
            Stage stage = new Stage();
            stage.initOwner(owner);
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle(task == null ? "Новая задача" : "Изменить задачу");
            stage.setResizable(false);
            Scene scene = new Scene(content);
            scene.getStylesheets().add(TaskDialogController.class.getResource("app.css").toExternalForm());
            stage.setScene(scene);
            controller.prepare(stage, task);
            stage.showAndWait();
            return Optional.ofNullable(controller.result);
        } catch (IOException exception) {
            throw new IllegalStateException("Не удалось открыть форму задачи.", exception);
        }
    }

    @FXML
    private void initialize() {
        priorityBox.getItems().setAll(TaskPriority.values());
        priorityBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(TaskPriority priority) {
                return priority == null ? "" : priority.getLabel();
            }

            @Override
            public TaskPriority fromString(String value) {
                return TaskPriority.fromStorage(value);
            }
        });
        dueDatePicker.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : DATE_FORMAT.format(date);
            }

            @Override
            public LocalDate fromString(String value) {
                if (value == null || value.isBlank()) {
                    return null;
                }
                return LocalDate.parse(value.trim(), DATE_FORMAT);
            }
        });
        dueDatePicker.setEditable(true);
    }

    private void prepare(Stage stage, Task task) {
        dialogStage = stage;
        titleLabel.setText(task == null ? "Новая задача" : "Изменить задачу");
        if (task == null) {
            priorityBox.setValue(TaskPriority.MEDIUM);
            dueDatePicker.setValue(LocalDate.now());
            dueTimeField.setText("18:00");
        } else {
            descriptionField.setText(task.description());
            dueDatePicker.setValue(task.dueAt().toLocalDate());
            dueTimeField.setText(TIME_FORMAT.format(task.dueAt().toLocalTime()));
            priorityBox.setValue(task.priority());
            noteArea.setText(task.note());
        }
    }

    @FXML
    private void onSave() {
        errorLabel.setText("");
        try {
            commitDatePickerText();
            String description = descriptionField.getText() == null ? "" : descriptionField.getText().trim();
            if (description.isEmpty()) {
                throw new IllegalArgumentException("Введите описание задачи.");
            }
            if (dueDatePicker.getValue() == null) {
                throw new IllegalArgumentException("Укажите срок задачи.");
            }
            LocalTime time;
            try {
                time = LocalTime.parse(dueTimeField.getText().trim(), TIME_FORMAT);
            } catch (DateTimeParseException exception) {
                throw new IllegalArgumentException("Введите время в формате ЧЧ:ММ, например 09:30.");
            }
            if (priorityBox.getValue() == null) {
                throw new IllegalArgumentException("Выберите приоритет.");
            }
            result = new TaskDetails(description, LocalDateTime.of(dueDatePicker.getValue(), time),
                    priorityBox.getValue(), noteArea.getText());
            dialogStage.close();
        } catch (DateTimeParseException exception) {
            errorLabel.setText("Введите дату в формате ДД.ММ.ГГГГ.");
        } catch (IllegalArgumentException exception) {
            errorLabel.setText(exception.getMessage());
        }
    }

    @FXML
    private void onCancel() {
        result = null;
        dialogStage.close();
    }

    private void commitDatePickerText() {
        if (dueDatePicker.getEditor().getText() != null && !dueDatePicker.getEditor().getText().isBlank()) {
            LocalDate parsedDate = dueDatePicker.getConverter().fromString(dueDatePicker.getEditor().getText().trim());
            if (!Objects.equals(parsedDate, dueDatePicker.getValue())) {
                dueDatePicker.setValue(parsedDate);
            }
        }
    }

}
