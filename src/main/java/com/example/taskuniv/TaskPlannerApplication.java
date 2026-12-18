package com.example.taskuniv;

import com.example.taskuniv.service.TaskService;
import com.example.taskuniv.storage.TaskRepository;
import com.example.taskuniv.ui.MainController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.List;

public class TaskPlannerApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        TaskRepository repository = new TaskRepository(TaskRepository.defaultFile());
        TaskRepository.LoadResult loadResult;
        try {
            loadResult = repository.load();
        } catch (IOException exception) {
            showStartupError("Не удалось прочитать файл задач.\n" + exception.getMessage());
            loadResult = new TaskRepository.LoadResult(List.of(), null);
        }

        TaskService taskService = new TaskService(repository, loadResult.tasks());
        FXMLLoader loader = new FXMLLoader(TaskPlannerApplication.class.getResource("/com/example/taskuniv/ui/main-view.fxml"));
        Scene scene = new Scene(loader.load());
        scene.getStylesheets().add(TaskPlannerApplication.class.getResource("/com/example/taskuniv/ui/app.css").toExternalForm());
        MainController controller = loader.getController();
        controller.setTaskService(taskService);

        stage.setTitle("Планировщик задач");
        stage.setMinWidth(760);
        stage.setMinHeight(520);
        stage.setWidth(940);
        stage.setHeight(640);
        stage.setScene(scene);
        stage.show();

        if (loadResult.warning() != null) {
            showStartupError(loadResult.warning());
        }
    }

    private void showStartupError(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Планировщик задач");
        alert.setHeaderText("Проблема с данными");
        alert.setContentText(message);
        alert.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
