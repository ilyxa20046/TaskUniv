package com.example.taskuniv.model;

import java.time.LocalDateTime;

public record TaskDetails(String description, LocalDateTime dueAt, TaskPriority priority, String note) {
    public TaskDetails {
        description = description == null ? "" : description.trim();
        note = note == null ? "" : note.trim();
        if (description.isEmpty()) {
            throw new IllegalArgumentException("Введите описание задачи.");
        }
        if (dueAt == null) {
            throw new IllegalArgumentException("Укажите срок задачи.");
        }
        if (priority == null) {
            throw new IllegalArgumentException("Выберите приоритет.");
        }
    }
}
