package com.example.taskuniv.model;

public enum TaskPriority {
    HIGH("Высокий", 3),
    MEDIUM("Средний", 2),
    LOW("Низкий", 1);

    private final String label;
    private final int weight;

    TaskPriority(String label, int weight) {
        this.label = label;
        this.weight = weight;
    }

    public String getLabel() {
        return label;
    }

    public int getWeight() {
        return weight;
    }

    public static TaskPriority fromStorage(String value) {
        for (TaskPriority priority : values()) {
            if (priority.name().equalsIgnoreCase(value) || priority.label.equalsIgnoreCase(value)) {
                return priority;
            }
        }
        throw new IllegalArgumentException("Неизвестный приоритет");
    }
}
