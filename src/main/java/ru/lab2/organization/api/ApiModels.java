package ru.lab2.organization.api;

import jakarta.validation.constraints.*;
import tools.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import tools.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import tools.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import ru.lab2.organization.model.Department;
import ru.lab2.organization.model.Employee;
import java.util.List;

/** Входные данные и представления REST API. */
public final class ApiModels {
    private ApiModels() {}

    @JacksonXmlRootElement(localName = "department")
    public record DepartmentInput(
            @NotBlank(message = "Введите название подразделения.")
            @Size(max = 120, message = "Название: не более 120 символов.") String name,
            @Size(max = 500, message = "Описание: не более 500 символов.") String description,
            @Positive(message = "Идентификатор родителя должен быть положительным.") Long parentId) {}

    @JacksonXmlRootElement(localName = "employee")
    public record EmployeeInput(
            @NotBlank(message = "Введите ФИО.") @Size(max = 200) String fullName,
            @NotBlank(message = "Введите email.") @Email(message = "Некорректный email.")
            @Size(max = 254) String email,
            @NotBlank(message = "Введите должность.") @Size(max = 120) String jobTitle,
            @NotNull(message = "Укажите подразделение.") @Positive Long departmentId) {}

    public record Links(String self, String departments, String employees, String related) {}

    @JacksonXmlRootElement(localName = "department")
    public record DepartmentData(Long id, String name, String description, Long parentId, Links links) {}

    @JacksonXmlRootElement(localName = "employee")
    public record EmployeeData(Long id, String fullName, String email, String jobTitle,
                               Long departmentId, Links links) {}

    @JacksonXmlRootElement(localName = "departments")
    public record Departments(
            @JacksonXmlElementWrapper(useWrapping = false)
            @JacksonXmlProperty(localName = "department") List<DepartmentData> items, Links links) {}

    @JacksonXmlRootElement(localName = "employees")
    public record Employees(
            @JacksonXmlElementWrapper(useWrapping = false)
            @JacksonXmlProperty(localName = "employee") List<EmployeeData> items, Links links) {}

    @JacksonXmlRootElement(localName = "error")
    public record ApiError(int status, String message, Links links) {}

    public static Links links(String base, String self, String related) {
        return new Links(self, base + "/departments", base + "/employees", related);
    }

    public static DepartmentData department(Department value, String base) {
        Long parentId = value.getParent() == null ? null : value.getParent().getId();
        return new DepartmentData(value.getId(), value.getName(), value.getDescription(), parentId,
                links(base, base + "/departments/" + value.getId(),
                        parentId == null ? null : base + "/departments/" + parentId));
    }

    public static EmployeeData employee(Employee value, String base) {
        Long departmentId = value.getDepartment().getId();
        return new EmployeeData(value.getId(), value.getFullName(), value.getEmail(), value.getJobTitle(),
                departmentId, links(base, base + "/employees/" + value.getId(),
                        base + "/departments/" + departmentId));
    }
}
