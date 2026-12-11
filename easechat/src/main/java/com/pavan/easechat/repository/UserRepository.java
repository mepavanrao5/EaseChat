
package com.pavan.easechat.repository;

import com.pavan.easechat.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    List<User> findByUsernameContainingIgnoreCaseAndIdNot(
            String username, Long userId
    );
}
