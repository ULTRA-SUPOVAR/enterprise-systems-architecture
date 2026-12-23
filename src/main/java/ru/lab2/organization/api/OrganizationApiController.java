package ru.lab2.organization.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.lab2.organization.service.OrganizationService;
import java.net.URI;
import static ru.lab2.organization.api.ApiModels.*;

@RestController
@RequestMapping(value = "/api", produces = {"application/json", "application/xml"})
public class OrganizationApiController {
    private final OrganizationService service;
    private final HttpServletRequest request;

    public OrganizationApiController(OrganizationService service, HttpServletRequest request) {
        this.service = service;
        this.request = request;
    }

    @GetMapping("/departments")
    public Departments departments() {
        String base = base();
        return new Departments(service.findDepartments().stream().map(d -> department(d, base)).toList(),
                links(base, base + "/departments", null));
    }

    @GetMapping("/departments/{id}")
    public DepartmentData getDepartment(@PathVariable Long id) {
        return department(service.findDepartment(id), base());
    }

    @PostMapping(value = "/departments", consumes = {"application/json", "application/xml"})
    public ResponseEntity<DepartmentData> createDepartment(@Valid @RequestBody DepartmentInput input) {
        Long id = service.createDepartment(input.name(), input.description(), input.parentId());
        return ResponseEntity.created(URI.create(base() + "/departments/" + id)).body(getDepartment(id));
    }

    @PutMapping(value = "/departments/{id}", consumes = {"application/json", "application/xml"})
    public DepartmentData updateDepartment(@PathVariable Long id, @Valid @RequestBody DepartmentInput input) {
        service.updateDepartment(id, input.name(), input.description(), input.parentId());
        return getDepartment(id);
    }

    @DeleteMapping("/departments/{id}")
    public ResponseEntity<Void> deleteDepartment(@PathVariable Long id) {
        service.deleteDepartment(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/employees")
    public Employees employees() {
        String base = base();
        return new Employees(service.findEmployees().stream().map(e -> employee(e, base)).toList(),
                links(base, base + "/employees", null));
    }

    @GetMapping("/employees/{id}")
    public EmployeeData getEmployee(@PathVariable Long id) {
        return employee(service.findEmployee(id), base());
    }

    @PostMapping(value = "/employees", consumes = {"application/json", "application/xml"})
    public ResponseEntity<EmployeeData> createEmployee(@Valid @RequestBody EmployeeInput input) {
        Long id = service.createEmployee(input.fullName(), input.email(), input.jobTitle(), input.departmentId());
        return ResponseEntity.created(URI.create(base() + "/employees/" + id)).body(getEmployee(id));
    }

    @PutMapping(value = "/employees/{id}", consumes = {"application/json", "application/xml"})
    public EmployeeData updateEmployee(@PathVariable Long id, @Valid @RequestBody EmployeeInput input) {
        service.updateEmployee(id, input.fullName(), input.email(), input.jobTitle(), input.departmentId());
        return getEmployee(id);
    }

    @DeleteMapping("/employees/{id}")
    public ResponseEntity<Void> deleteEmployee(@PathVariable Long id) {
        service.deleteEmployee(id);
        return ResponseEntity.noContent().build();
    }

    private String base() {
        return request.getContextPath() + "/api";
    }
}
