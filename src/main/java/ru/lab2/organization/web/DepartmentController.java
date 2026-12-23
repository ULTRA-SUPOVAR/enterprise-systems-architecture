package ru.lab2.organization.web;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.lab2.organization.model.Department;
import ru.lab2.organization.service.BusinessException;
import ru.lab2.organization.service.OrganizationService;

@Controller
@RequestMapping("/departments")
public class DepartmentController {
    private final OrganizationService service;

    public DepartmentController(OrganizationService service) {
        this.service = service;
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("departmentForm", new DepartmentForm());
        prepare(null, model);
        return "department";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Department department = service.findDepartment(id);
        DepartmentForm form = new DepartmentForm();
        form.setName(department.getName());
        form.setDescription(department.getDescription());
        form.setParentId(department.getParent() == null ? null : department.getParent().getId());
        model.addAttribute("departmentForm", form);
        prepare(department, model);
        return "department";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("departmentForm") DepartmentForm form,
                         BindingResult errors, Model model, RedirectAttributes redirect) {
        return save(null, form, errors, model, redirect);
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id,
                         @Valid @ModelAttribute("departmentForm") DepartmentForm form,
                         BindingResult errors, Model model, RedirectAttributes redirect) {
        return save(id, form, errors, model, redirect);
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean confirm,
                         RedirectAttributes redirect) {
        if (!confirm) {
            redirect.addFlashAttribute("error", "Подтвердите удаление подразделения.");
        } else {
            try {
                service.deleteDepartment(id);
                redirect.addFlashAttribute("success", "Подразделение удалено.");
                return "redirect:/";
            } catch (BusinessException exception) {
                redirect.addFlashAttribute("error", exception.getMessage());
            }
        }
        return "redirect:/departments/" + id + "/edit#delete-section";
    }

    private String save(Long id, DepartmentForm form, BindingResult errors,
                        Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                if (id == null) {
                    service.createDepartment(form.getName(), form.getDescription(), form.getParentId());
                } else {
                    service.updateDepartment(id, form.getName(), form.getDescription(), form.getParentId());
                }
                redirect.addFlashAttribute("success",
                        id == null ? "Подразделение создано." : "Подразделение сохранено.");
                return "redirect:/";
            } catch (BusinessException exception) {
                errors.reject("business", exception.getMessage());
            }
        }
        prepare(id == null ? null : service.findDepartment(id), model);
        return "department";
    }

    private void prepare(Department department, Model model) {
        Long id = department == null ? null : department.getId();
        DepartmentTree tree = new DepartmentTree(service.findParentOptions(id));
        model.addAttribute("departmentId", id);
        model.addAttribute("editing", department != null);
        model.addAttribute("rootDepartment", department != null && department.getParent() == null);
        model.addAttribute("savedName", department == null ? "" : department.getName());
        model.addAttribute("parentOptions", tree.getDepartments());
        model.addAttribute("parentLabels", tree.getLabels());
    }
}
