package ru.lab2.organization.web;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.lab2.organization.model.Employee;
import ru.lab2.organization.service.BusinessException;
import ru.lab2.organization.service.OrganizationService;

@Controller
@RequestMapping("/employees")
public class EmployeeController {
    private final OrganizationService service;

    public EmployeeController(OrganizationService service) {
        this.service = service;
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("employeeForm", new EmployeeForm());
        prepare(null, model);
        return "employee";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Employee employee = service.findEmployee(id);
        EmployeeForm form = new EmployeeForm();
        form.setFullName(employee.getFullName());
        form.setEmail(employee.getEmail());
        form.setJobTitle(employee.getJobTitle());
        form.setDepartmentId(employee.getDepartment().getId());
        model.addAttribute("employeeForm", form);
        prepare(employee, model);
        return "employee";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("employeeForm") EmployeeForm form,
                         BindingResult errors, Model model, RedirectAttributes redirect) {
        return save(null, form, errors, model, redirect);
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("employeeForm") EmployeeForm form,
                         BindingResult errors, Model model, RedirectAttributes redirect) {
        return save(id, form, errors, model, redirect);
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean confirm,
                         RedirectAttributes redirect) {
        if (!confirm) {
            redirect.addFlashAttribute("error", "Подтвердите удаление сотрудника.");
        } else {
            try {
                service.deleteEmployee(id);
                redirect.addFlashAttribute("success", "Сотрудник удалён.");
                return "redirect:/";
            } catch (BusinessException exception) {
                redirect.addFlashAttribute("error", exception.getMessage());
            }
        }
        return "redirect:/employees/" + id + "/edit#delete-section";
    }

    private String save(Long id, EmployeeForm form, BindingResult errors,
                        Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                if (id == null) {
                    service.createEmployee(form.getFullName(), form.getEmail(),
                            form.getJobTitle(), form.getDepartmentId());
                } else {
                    service.updateEmployee(id, form.getFullName(), form.getEmail(),
                            form.getJobTitle(), form.getDepartmentId());
                }
                redirect.addFlashAttribute("success", id == null ? "Сотрудник создан." : "Сотрудник сохранён.");
                return "redirect:/";
            } catch (BusinessException exception) {
                errors.reject("business", exception.getMessage());
            }
        }
        prepare(id == null ? null : service.findEmployee(id), model);
        return "employee";
    }

    private void prepare(Employee employee, Model model) {
        DepartmentTree tree = new DepartmentTree(service.findDepartments());
        model.addAttribute("employeeId", employee == null ? null : employee.getId());
        model.addAttribute("editing", employee != null);
        model.addAttribute("savedName", employee == null ? "" : employee.getFullName());
        model.addAttribute("departments", tree.getDepartments());
        model.addAttribute("departmentLabels", tree.getLabels());
    }
}
