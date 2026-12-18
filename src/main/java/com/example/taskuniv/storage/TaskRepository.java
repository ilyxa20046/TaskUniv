package com.example.taskuniv.storage;

import com.example.taskuniv.model.Task;
import com.example.taskuniv.model.TaskPriority;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TaskRepository {
    private final Path file;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public TaskRepository(Path file) {
        this.file = file;
    }

    public static Path defaultFile() {
        return Path.of(System.getProperty("user.home"), ".task-planner", "tasks.json");
    }

    public LoadResult load() throws IOException {
        if (Files.notExists(file)) {
            save(List.of());
            return new LoadResult(List.of(), null);
        }

        String content = Files.readString(file, StandardCharsets.UTF_8);
        JsonElement root;
        try {
            root = JsonParser.parseString(content);
        } catch (JsonParseException | IllegalStateException exception) {
            return new LoadResult(List.of(), "Файл задач повреждён. Сохраните нужные данные из резервной копии и проверьте tasks.json.");
        }
        if (!root.isJsonArray()) {
            return new LoadResult(List.of(), "Файл задач имеет неверный формат. Ожидался список задач.");
        }

        List<Task> tasks = new ArrayList<>();
        int skipped = 0;
        for (JsonElement element : root.getAsJsonArray()) {
            try {
                tasks.add(parseTask(element));
            } catch (RuntimeException exception) {
                skipped++;
            }
        }
        String warning = skipped == 0 ? null
                : "Пропущено повреждённых или неполных записей: " + skipped + ". Остальные задачи загружены.";
        return new LoadResult(List.copyOf(tasks), warning);
    }

    public void save(List<Task> tasks) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        Files.createDirectories(parent);
        JsonArray array = new JsonArray();
        for (Task task : tasks) {
            JsonObject item = new JsonObject();
            item.addProperty("id", task.id().toString());
            item.addProperty("description", task.description());
            item.addProperty("dueAt", task.dueAt().toString());
            item.addProperty("priority", task.priority().name());
            item.addProperty("note", task.note());
            item.addProperty("completed", task.completed());
            if (task.completedAt() == null) {
                item.add("completedAt", null);
            } else {
                item.addProperty("completedAt", task.completedAt().toString());
            }
            array.add(item);
        }

        Path temporaryFile = parent.resolve(file.getFileName() + ".tmp");
        Files.writeString(temporaryFile, gson.toJson(array), StandardCharsets.UTF_8);
        try {
            Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    private Task parseTask(JsonElement element) {
        if (element == null || !element.isJsonObject()) {
            throw new IllegalArgumentException("Запись задачи должна быть объектом.");
        }
        JsonObject item = element.getAsJsonObject();
        UUID id = UUID.fromString(requiredString(item, "id"));
        String description = requiredString(item, "description").trim();
        LocalDateTime dueAt = LocalDateTime.parse(requiredString(item, "dueAt"));
        TaskPriority priority = TaskPriority.fromStorage(requiredString(item, "priority"));
        String note = optionalString(item, "note", "");
        JsonElement completedElement = item.get("completed");
        if (completedElement == null || !completedElement.isJsonPrimitive()
                || !completedElement.getAsJsonPrimitive().isBoolean()) {
            throw new IllegalArgumentException("Отсутствует статус выполнения.");
        }
        boolean completed = completedElement.getAsBoolean();
        String completedAtValue = optionalString(item, "completedAt", null);
        LocalDateTime completedAt = completedAtValue == null || completedAtValue.isBlank()
                ? null : LocalDateTime.parse(completedAtValue);
        return new Task(id, description, dueAt, priority, note, completed, completedAt);
    }

    private String requiredString(JsonObject item, String key) {
        JsonElement value = item.get(key);
        if (value == null || value.isJsonNull() || !value.isJsonPrimitive()
                || !value.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Отсутствует поле " + key);
        }
        return value.getAsString();
    }

    private String optionalString(JsonObject item, String key, String fallback) {
        JsonElement value = item.get(key);
        if (value == null || value.isJsonNull()) {
            return fallback;
        }
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Поле " + key + " имеет неверный тип");
        }
        return value.getAsString();
    }

    public record LoadResult(List<Task> tasks, String warning) {
    }
}
