package com.example.taskuniv.service;

import com.example.taskuniv.model.Task;
import com.example.taskuniv.model.TaskDetails;
import com.example.taskuniv.storage.TaskRepository;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class TaskService {
    private static final Comparator<Task> TASK_ORDER = Comparator
            .comparing(Task::dueAt)
            .thenComparing(Comparator.comparingInt((Task task) -> task.priority().getWeight()).reversed());

    private final TaskRepository repository;
    private List<Task> tasks;

    public TaskService(TaskRepository repository, List<Task> initialTasks) {
        this.repository = repository;
        this.tasks = new ArrayList<>(initialTasks);
    }

    public List<Task> getCurrentTasks(LocalDateTime now) {
        return tasks.stream().filter(task -> !task.completed() && !task.dueAt().isBefore(now))
                .sorted(TASK_ORDER).toList();
    }

    public List<Task> getOverdueTasks(LocalDateTime now) {
        return tasks.stream().filter(task -> !task.completed() && task.dueAt().isBefore(now))
                .sorted(TASK_ORDER).toList();
    }

    public List<Task> getCompletedTasks() {
        return tasks.stream().filter(Task::completed).sorted(TASK_ORDER).toList();
    }

    public Task add(TaskDetails details) throws IOException {
        Task created = new Task(UUID.randomUUID(), details.description(), details.dueAt(), details.priority(),
                details.note(), false, null);
        List<Task> candidate = new ArrayList<>(tasks);
        candidate.add(created);
        commit(candidate);
        return created;
    }

    public void update(UUID id, TaskDetails details) throws IOException {
        List<Task> candidate = new ArrayList<>(tasks);
        int index = findIndex(candidate, id);
        candidate.set(index, candidate.get(index).withDetails(details));
        commit(candidate);
    }

    public void delete(UUID id) throws IOException {
        List<Task> candidate = new ArrayList<>(tasks);
        candidate.remove(findIndex(candidate, id));
        commit(candidate);
    }

    public void markCompleted(UUID id, LocalDateTime time) throws IOException {
        List<Task> candidate = new ArrayList<>(tasks);
        int index = findIndex(candidate, id);
        candidate.set(index, candidate.get(index).markCompleted(time));
        commit(candidate);
    }

    public void reopen(UUID id) throws IOException {
        List<Task> candidate = new ArrayList<>(tasks);
        int index = findIndex(candidate, id);
        candidate.set(index, candidate.get(index).reopen());
        commit(candidate);
    }

    private int findIndex(List<Task> source, UUID id) {
        for (int index = 0; index < source.size(); index++) {
            if (source.get(index).id().equals(id)) {
                return index;
            }
        }
        throw new IllegalArgumentException("Задача больше не существует.");
    }

    private void commit(List<Task> candidate) throws IOException {
        repository.save(candidate);
        tasks = candidate;
    }
}
