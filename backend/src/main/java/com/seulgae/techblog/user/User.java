package com.seulgae.techblog.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

/**
 * 블로그 계정입니다. 지금은 관리자 한 명만 씁니다.
 * @author seulgae
 * @version 1.0, 관리자 계정 저장
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Column(nullable = false)
    private short grade;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(name = "signup_source", nullable = false, length = 100)
    private String signupSource;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected User() {
    }

    public User(String username, String passwordHash, String role) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.grade = (short) ("ADMIN".equals(role) ? 3 : 1);
        this.email = username + "@local.invalid";
        this.name = username;
        this.signupSource = "";
        this.status = "ACTIVE";
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    /** 등급에서 구한 권한 이름이다. 3 이면 ADMIN 이다(회원 도메인은 Task 3 에서 확장). */
    public String getRole() { return grade == 3 ? "ADMIN" : "USER"; }

    public void changePasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }
}
