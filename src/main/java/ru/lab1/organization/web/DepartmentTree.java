package ru.lab1.organization.web;

import ru.lab1.organization.model.Department;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/** Порядок обхода, глубина и подписи подразделений для интерфейса. */
public final class DepartmentTree {

    private final List<Department> departments = new ArrayList<>();
    private final Map<Long, Integer> depths = new HashMap<>();
    private final Map<Long, String> labels = new HashMap<>();

    public DepartmentTree(List<Department> source) {
        Map<Long, List<Department>> children = new HashMap<>();
        List<Department> roots = new ArrayList<>();
        for (Department department : source) {
            if (department.getParent() == null) {
                roots.add(department);
            } else {
                children.computeIfAbsent(department.getParent().getId(), key -> new ArrayList<>())
                        .add(department);
            }
        }

        var pending = new ArrayDeque<Node>();
        for (int i = roots.size() - 1; i >= 0; i--) {
            pending.push(new Node(roots.get(i), 0, roots.get(i).getName()));
        }
        var visited = new HashSet<Long>();
        while (!pending.isEmpty()) {
            Node node = pending.pop();
            Long id = node.department().getId();
            if (!visited.add(id)) {
                throw new IllegalStateException("В структуре подразделений обнаружен цикл.");
            }
            departments.add(node.department());
            depths.put(id, node.depth());
            labels.put(id, node.path());
            List<Department> nested = children.getOrDefault(id, List.of());
            for (int i = nested.size() - 1; i >= 0; i--) {
                Department child = nested.get(i);
                pending.push(new Node(child, node.depth() + 1, node.path() + " / " + child.getName()));
            }
        }
        if (departments.size() != source.size()) {
            throw new IllegalStateException("Не все подразделения связаны с корнем.");
        }
    }

    public List<Department> getDepartments() {
        return List.copyOf(departments);
    }

    public Map<Long, Integer> getDepths() {
        return Map.copyOf(depths);
    }

    public Map<Long, String> getLabels() {
        return Map.copyOf(labels);
    }

    private record Node(Department department, int depth, String path) {
    }
}
