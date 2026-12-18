package com.example.taskuniv.model;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public record Task(
        UUID id,
        String description,
        LocalDateTime dueAt,
        TaskPriority priority,
        String note,
        boolean completed,
        LocalDateTime completedAt
) {
    public Task {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(dueAt, "dueAt");
        Objects.requireNonNull(priority, "priority");
        description = Objects.requireNonNull(description, "description").trim();
        note = note == null ? "" : note;
        if (description.isEmpty()) {
            throw new IllegalArgumentException("Описание задачи не может быть пустым.");
        }
        if (completed != (completedAt != null)) {
            throw new IllegalArgumentException("Дата выполнения должна соответствовать статусу задачи.");
        }
    }

    public Task withDetails(TaskDetails details) {
        return new Task(id, details.description(), details.dueAt(), details.priority(), details.note(), completed, completedAt);
    }

    public Task markCompleted(LocalDateTime time) {
        return new Task(id, description, dueAt, priority, note, true, Objects.requireNonNull(time));
    }

    public Task reopen() {
        return new Task(id, description, dueAt, priority, note, false, null);
    }
}
