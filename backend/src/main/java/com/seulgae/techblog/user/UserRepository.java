package com.seulgae.techblog.user;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** 계정 조회·저장. */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);
}
