package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    List<User> findAllByOrderByUserId();

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByUsernameAndUserIdNot(String username, long userId);

    boolean existsByEmailIgnoreCaseAndUserIdNot(String email, long userId);
}
