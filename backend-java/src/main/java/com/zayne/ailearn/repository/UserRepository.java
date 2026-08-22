package com.zayne.ailearn.repository;

import com.zayne.ailearn.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    /** 账号密码登录用 */
    Optional<User> findByUsername(String username);

    /** 预留微信/第三方登录 */
    Optional<User> findByOpenid(String openid);

    boolean existsByUsername(String username);
}
