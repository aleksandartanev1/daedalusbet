package daedalus.daedalusbet.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "customers")
@Getter
@Setter
@NoArgsConstructor
public class Customer extends User{
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal balance = BigDecimal.ZERO;

    @Column(precision = 12, scale = 2)
    private BigDecimal dailyLimit;


    public Customer(long userId, String username, String email, String password, LocalDate dateOfBirth, BigDecimal balance, BigDecimal dailyLimit) {
        super(userId, username, email, password, dateOfBirth);
        this.balance = balance;
        this.dailyLimit = dailyLimit;
    }
}
