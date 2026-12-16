package daedalus.daedalusbet.model;


import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "employees")
@Getter
@Setter
@NoArgsConstructor
public class Employee extends User {
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EmployeeRole role;

    public Employee(long userId, String username, String email, String password, LocalDate dateOfBirth, EmployeeRole role) {
        super(userId, username, email, password, dateOfBirth);
        this.role = role;
    }
}
