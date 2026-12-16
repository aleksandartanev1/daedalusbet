package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {
}
