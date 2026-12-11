package vn.bluemoon.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.bluemoon.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {}
