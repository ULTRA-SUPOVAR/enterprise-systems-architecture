package ru.lab1.organization.web;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;
import ru.lab1.organization.model.Department;
import ru.lab1.organization.model.Employee;
import ru.lab1.organization.service.OrganizationService;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Данные страницы на один HTTP-запрос; доступ к БД делегирован EJB. */
@Named("homeView")
@RequestScoped
public class HomeView {

    private static final Logger LOGGER = Logger.getLogger(HomeView.class.getName());
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    @EJB
    private OrganizationService organizationService;

    private final LocalDateTime requestTime = LocalDateTime.now();
    private List<Department> departments = List.of();
    private List<Employee> employees = List.of();
    private Map<Long, Integer> departmentDepths = Map.of();
    private boolean loadFailed;

    @PostConstruct
    public void loadData() {
        // Геттеры страницы больше не выполняют запросов.
        try {
            DepartmentTree tree = new DepartmentTree(organizationService.findDepartments());
            departments = tree.getDepartments();
            departmentDepths = tree.getDepths();
            employees = organizationService.findEmployees();
        } catch (RuntimeException exception) {
            departments = List.of();
            employees = List.of();
            departmentDepths = Map.of();
            loadFailed = true;
            LOGGER.log(Level.SEVERE, "Не удалось загрузить справочники организации", exception);
        }
    }

    public List<Department> getDepartments() {
        return departments;
    }

    public List<Employee> getEmployees() {
        return employees;
    }

    public int getDepartmentCount() {
        return departments.size();
    }

    public int getEmployeeCount() {
        return employees.size();
    }

    public int departmentDepth(Long id) {
        return departmentDepths.getOrDefault(id, 0);
    }

    public boolean isLoadFailed() {
        return loadFailed;
    }

    public String getServerTime() {
        return requestTime.format(TIME_FORMAT);
    }
}
