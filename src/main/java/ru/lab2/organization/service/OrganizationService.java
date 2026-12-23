package ru.lab2.organization.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.context.ApplicationEventPublisher;
import ru.lab2.organization.messaging.ChangeEvent;
import static ru.lab2.organization.messaging.ChangeEvent.Operation.*;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.Validator;
import ru.lab2.organization.model.Department;
import ru.lab2.organization.model.Employee;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Операции справочника. */
@Service
@Transactional(readOnly = true)
public class OrganizationService {

    @PersistenceContext
    private EntityManager entityManager;

    private final Validator validator;
    private final ApplicationEventPublisher events;

    public OrganizationService(Validator validator, ApplicationEventPublisher events) {
        this.validator = validator;
        this.events = events;
    }

    public List<Department> findDepartments() {
        return entityManager.createQuery(
                "SELECT d FROM Department d LEFT JOIN FETCH d.parent ORDER BY d.name, d.id",
                Department.class).getResultList();
    }

    public List<Employee> findEmployees() {
        return entityManager.createQuery(
                "SELECT e FROM Employee e JOIN FETCH e.department ORDER BY e.fullName, e.id",
                Employee.class).getResultList();
    }

    public Department findDepartment(Long id) {
        if (id == null || id <= 0) {
            throw new EntityNotFoundException("Подразделение не найдено.");
        }
        List<Department> result = entityManager.createQuery(
                "SELECT d FROM Department d LEFT JOIN FETCH d.parent WHERE d.id = :id",
                Department.class).setParameter("id", id).getResultList();
        if (result.isEmpty()) {
            throw new EntityNotFoundException("Подразделение не найдено.");
        }
        return result.getFirst();
    }

    public List<Department> findParentOptions(Long editedId) {
        List<Department> departments = findDepartments();
        if (editedId == null) {
            return departments;
        }

        Map<Long, List<Long>> children = new HashMap<>();
        for (Department department : departments) {
            if (department.getParent() != null) {
                children.computeIfAbsent(department.getParent().getId(), key -> new ArrayList<>())
                        .add(department.getId());
            }
        }

        Set<Long> excluded = new HashSet<>();
        var pending = new ArrayDeque<Long>();
        pending.add(editedId);
        while (!pending.isEmpty()) {
            Long id = pending.removeFirst();
            if (excluded.add(id)) {
                pending.addAll(children.getOrDefault(id, List.of()));
            }
        }
        return departments.stream().filter(d -> !excluded.contains(d.getId())).toList();
    }

    @Transactional
    public Long createDepartment(String name, String description, Long parentId) {
        String normalizedName = normalizeName(name);
        String normalizedDescription = normalizeDescription(description);
        Department root = lockRoot();
        Department parent = requireParent(parentId);
        checkParent(null, parent, root);
        checkDuplicateName(normalizedName, parent, null);

        Department department = new Department();
        department.setName(normalizedName);
        department.setDescription(normalizedDescription);
        department.setParent(parent);
        entityManager.persist(department);
        entityManager.flush();
        events.publishEvent(ChangeEvent.of(INSERT, department));
        return department.getId();
    }

    @Transactional
    public void updateDepartment(Long id, String name, String description, Long parentId) {
        String normalizedName = normalizeName(name);
        String normalizedDescription = normalizeDescription(description);
        Department root = lockRoot();
        Department department = findDepartment(id);
        Department parent;

        if (Objects.equals(department.getId(), root.getId())) {
            if (parentId != null) {
                throw new BusinessException("Корневое подразделение нельзя перемещать.");
            }
            parent = null;
        } else {
            parent = requireParent(parentId);
            checkParent(department.getId(), parent, root);
        }
        checkDuplicateName(normalizedName, parent, department.getId());

        department.setName(normalizedName);
        department.setDescription(normalizedDescription);
        department.setParent(parent);
        entityManager.flush();
        events.publishEvent(ChangeEvent.of(UPDATE, department));
    }

    @Transactional
    public void deleteDepartment(Long id) {
        Department root = lockRoot();
        Department department = findDepartment(id);
        if (Objects.equals(department.getId(), root.getId())) {
            throw new BusinessException("Корневое подразделение нельзя удалить.");
        }
        long children = entityManager.createQuery(
                        "SELECT COUNT(d) FROM Department d WHERE d.parent.id = :id", Long.class)
                .setParameter("id", id).getSingleResult();
        if (children > 0) {
            throw new BusinessException("Сначала переместите или удалите дочерние подразделения.");
        }
        long employees = entityManager.createQuery(
                        "SELECT COUNT(e) FROM Employee e WHERE e.department.id = :id", Long.class)
                .setParameter("id", id).getSingleResult();
        if (employees > 0) {
            throw new BusinessException("В подразделении есть сотрудники. Сначала переведите или удалите их.");
        }
        ChangeEvent event = ChangeEvent.of(DELETE, department);
        entityManager.remove(department);
        entityManager.flush();
        events.publishEvent(event);
    }

    public Employee findEmployee(Long id) {
        if (id == null || id <= 0) {
            throw new EntityNotFoundException("Сотрудник не найден.");
        }
        List<Employee> result = entityManager.createQuery(
                        "SELECT e FROM Employee e JOIN FETCH e.department WHERE e.id = :id", Employee.class)
                .setParameter("id", id).getResultList();
        if (result.isEmpty()) {
            throw new EntityNotFoundException("Сотрудник не найден.");
        }
        return result.getFirst();
    }

    @Transactional
    public Long createEmployee(String fullName, String email, String jobTitle, Long departmentId) {
        return saveEmployee(null, fullName, email, jobTitle, departmentId);
    }

    @Transactional
    public void updateEmployee(Long id, String fullName, String email, String jobTitle, Long departmentId) {
        if (id == null) {
            throw new EntityNotFoundException("Сотрудник не найден.");
        }
        saveEmployee(id, fullName, email, jobTitle, departmentId);
    }

    @Transactional
    public void deleteEmployee(Long id) {
        lockRoot();
        Employee employee = findEmployee(id);
        ChangeEvent event = ChangeEvent.of(DELETE, employee);
        entityManager.remove(employee);
        entityManager.flush();
        events.publishEvent(event);
    }

    private Long saveEmployee(Long id, String fullName, String email, String jobTitle, Long departmentId) {
        String normalizedName = requiredEmployeeText(fullName, 200, "ФИО");
        String normalizedTitle = requiredEmployeeText(jobTitle, 120, "Должность");
        String normalizedEmail = normalizeEmail(email);

        Department root = lockRoot();
        Employee employee = id == null ? new Employee() : findEmployee(id);
        if (departmentId == null) {
            throw new BusinessException("Выберите подразделение сотрудника.");
        }
        Department department = entityManager.find(Department.class, departmentId);
        if (department == null) {
            throw new BusinessException("Выбранное подразделение больше не существует.");
        }
        checkParent(null, department, root);

        String query = "SELECT COUNT(e) FROM Employee e WHERE LOWER(e.email) = LOWER(:email)"
                + (id == null ? "" : " AND e.id <> :id");
        var duplicate = entityManager.createQuery(query, Long.class).setParameter("email", normalizedEmail);
        if (id != null) {
            duplicate.setParameter("id", id);
        }
        if (duplicate.getSingleResult() > 0) {
            throw new BusinessException("Сотрудник с таким email уже существует.");
        }

        employee.setFullName(normalizedName);
        employee.setEmail(normalizedEmail);
        employee.setJobTitle(normalizedTitle);
        employee.setDepartment(department);
        if (id == null) {
            entityManager.persist(employee);
        }
        entityManager.flush();
        events.publishEvent(ChangeEvent.of(id == null ? INSERT : UPDATE, employee));
        return employee.getId();
    }

    private String requiredEmployeeText(String value, int maxLength, String label) {
        if (value == null || value.isBlank()) {
            throw new BusinessException("Поле «" + label + "» обязательно.");
        }
        String result = value.strip();
        if (result.length() > maxLength) {
            throw new BusinessException("Поле «" + label + "»: не более " + maxLength + " символов.");
        }
        return result;
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new BusinessException("Введите email.");
        }
        String result = email.strip().toLowerCase(Locale.ROOT);
        if (!result.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
                || !validator.validateValue(Employee.class, "email", result).isEmpty()) {
            throw new BusinessException("Введите корректный email длиной не более 254 символов.");
        }
        return result;
    }

    private Department lockRoot() {
        List<Department> roots = entityManager.createQuery(
                        "SELECT d FROM Department d WHERE d.parent IS NULL", Department.class)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .setHint("jakarta.persistence.lock.timeout", 5000)
                .getResultList();
        if (roots.size() != 1) {
            throw new BusinessException("В структуре должен быть один корневой отдел.");
        }
        return roots.getFirst();
    }

    private Department requireParent(Long parentId) {
        if (parentId == null) {
            throw new BusinessException("Выберите родительское подразделение.");
        }
        Department parent = entityManager.find(Department.class, parentId);
        if (parent == null) {
            throw new BusinessException("Выбранное родительское подразделение больше не существует.");
        }
        return parent;
    }

    private void checkParent(Long editedId, Department parent, Department root) {
        Set<Long> visited = new HashSet<>();
        Department current = parent;
        while (current != null) {
            if (Objects.equals(current.getId(), editedId)) {
                throw new BusinessException(
                        "Нельзя переместить подразделение в себя или в своё дочернее подразделение.");
            }
            if (!visited.add(current.getId())) {
                throw new BusinessException("В выбранной ветке уже есть цикл. Проверьте структуру.");
            }
            if (current.getParent() == null && !Objects.equals(current.getId(), root.getId())) {
                throw new BusinessException("Выбранный родитель не связан с корнем организации.");
            }
            current = current.getParent();
        }
    }

    private void checkDuplicateName(String name, Department parent, Long editedId) {
        String query = "SELECT COUNT(d) FROM Department d WHERE d.name = :name AND "
                + (parent == null ? "d.parent IS NULL" : "d.parent.id = :parentId")
                + (editedId == null ? "" : " AND d.id <> :id");
        var duplicate = entityManager.createQuery(query, Long.class).setParameter("name", name);
        if (parent != null) {
            duplicate.setParameter("parentId", parent.getId());
        }
        if (editedId != null) {
            duplicate.setParameter("id", editedId);
        }
        if (duplicate.getSingleResult() > 0) {
            throw new BusinessException("У выбранного родителя уже есть подразделение с таким названием.");
        }
    }

    private String normalizeName(String name) {
        if (name == null || name.isBlank()) {
            throw new BusinessException("Введите название подразделения.");
        }
        String result = name.strip();
        if (result.length() > 120) {
            throw new BusinessException("Название не должно быть длиннее 120 символов.");
        }
        return result;
    }

    private String normalizeDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        String result = description.strip();
        if (result.length() > 500) {
            throw new BusinessException("Описание не должно быть длиннее 500 символов.");
        }
        return result;
    }
}
