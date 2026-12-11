
package com.enterprise;

import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final List<Employee> employees =
            new ArrayList<>();

    public EmployeeController() {

        employees.add(
            new Employee(1, "John", "DevOps")
        );

        employees.add(
            new Employee(2, "David", "Cloud")
        );

        employees.add(
            new Employee(3, "Smith", "Development")
        );
    }

    @GetMapping
    public List<Employee> getEmployees() {
        return employees;
    }

    @GetMapping("/{id}")
    public Employee getEmployee(@PathVariable int id) {

        return employees.stream()
                .filter(e -> e.getId() == id)
                .findFirst()
                .orElse(null);
    }

    @PostMapping
    public Employee addEmployee(
            @RequestBody Employee employee) {

        employees.add(employee);

        return employee;
    }
}
