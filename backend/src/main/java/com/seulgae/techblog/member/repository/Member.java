package com.seulgae.techblog.member.repository;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

/**
 * 블로그 회원(users 테이블)이다. 등급과 상태로 권한을 정한다.
 *
 * @author seulgae
 * @version 1.0, 회원 등급·상태·승인 정보 매핑
 * @see MemberGrade
 */
@Entity
@Table(name = "tb_blog_member")
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Convert(converter = MemberGrade.JpaConverter.class)
    @Column(nullable = false)
    private MemberGrade grade;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(name = "signup_source", nullable = false, length = 100)
    private String signupSource;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MemberStatus status;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "approved_at")
    private OffsetDateTime approvedAt;

    @Column(name = "approved_by")
    private Long approvedBy;

    protected Member() {
    }

    private Member(String username, String passwordHash, String email, String name, String signupSource,
                   MemberGrade grade, MemberStatus status) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.email = email;
        this.name = name;
        this.signupSource = signupSource == null ? "" : signupSource;
        this.grade = grade;
        this.status = status;
    }

    /**
     * 승인 대기 상태의 일반 회원을 만든다.
     *
     * @param username 아이디
     * @param passwordHash BCrypt 해시
     * @param email 소문자로 정규화한 이메일
     * @param name 이름
     * @param signupSource 가입 경로
     * @return 새 회원
     */
    public static Member signup(String username, String passwordHash, String email, String name,
                                String signupSource) {
        return new Member(username, passwordHash, email, name, signupSource, MemberGrade.MEMBER,
                MemberStatus.PENDING);
    }

    /**
     * 승인 완료 상태의 관리자를 만든다.
     *
     * @param username 아이디
     * @param passwordHash BCrypt 해시
     * @param email 소문자로 정규화한 이메일
     * @param name 이름
     * @param approvedAt 승인 시각
     * @return 새 관리자
     */
    public static Member admin(String username, String passwordHash, String email, String name,
                               OffsetDateTime approvedAt) {
        Member member = new Member(username, passwordHash, email, name, "", MemberGrade.ADMIN, MemberStatus.ACTIVE);
        member.approvedAt = approvedAt;
        return member;
    }

    /**
     * 관리자 등급·ACTIVE 로 바꾸고 비밀번호를 교체한다. email·name 이 null 이면 그대로 둔다.
     *
     * @param passwordHash 새 BCrypt 해시
     * @param email 새 이메일 또는 null
     * @param name 새 이름 또는 null
     * @param now 승인 시각(아직 승인 전일 때만 기록)
     */
    public void promoteToAdmin(String passwordHash, String email, String name, OffsetDateTime now) {
        this.passwordHash = passwordHash;
        if (email != null) {
            this.email = email;
        }
        if (name != null) {
            this.name = name;
        }
        this.grade = MemberGrade.ADMIN;
        this.status = MemberStatus.ACTIVE;
        if (approvedAt == null) {
            approvedAt = now;
        }
    }

    /**
     * 상태를 바꾼다. 승인 대기·거절 상태에서 ACTIVE 가 되면 승인 시각과 승인한 관리자를 기록한다.
     *
     * @param newStatus 새 상태
     * @param approverId 변경한 관리자 식별자
     * @param now 변경 시각
     */
    public void changeStatus(MemberStatus newStatus, Long approverId, OffsetDateTime now) {
        boolean approving = newStatus == MemberStatus.ACTIVE
                && (status == MemberStatus.PENDING || status == MemberStatus.REJECTED);
        this.status = newStatus;
        if (approving) {
            this.approvedAt = now;
            this.approvedBy = approverId;
        }
    }

    /**
     * 등급을 바꾼다.
     *
     * @param newGrade 새 등급
     */
    public void changeGrade(MemberGrade newGrade) {
        this.grade = newGrade;
    }

    /**
     * 식별자을(를) 반환한다.
     *
     * @return 식별자
     */
    public Long getId() { return id; }

    /**
     * 아이디을(를) 반환한다.
     *
     * @return 아이디
     */
    public String getUsername() { return username; }

    /**
     * BCrypt 해시을(를) 반환한다.
     *
     * @return BCrypt 해시
     */
    public String getPasswordHash() { return passwordHash; }

    /**
     * 등급을(를) 반환한다.
     *
     * @return 등급
     */
    public MemberGrade getGrade() { return grade; }

    /**
     * 이메일을(를) 반환한다.
     *
     * @return 이메일
     */
    public String getEmail() { return email; }

    /**
     * 이름을(를) 반환한다.
     *
     * @return 이름
     */
    public String getName() { return name; }

    /**
     * 가입 경로을(를) 반환한다.
     *
     * @return 가입 경로
     */
    public String getSignupSource() { return signupSource; }

    /**
     * 상태을(를) 반환한다.
     *
     * @return 상태
     */
    public MemberStatus getStatus() { return status; }

    /**
     * 가입 시각을(를) 반환한다.
     *
     * @return 가입 시각
     */
    public OffsetDateTime getCreatedAt() { return createdAt; }

    /**
     * 승인 시각을(를) 반환한다.
     *
     * @return 승인 시각
     */
    public OffsetDateTime getApprovedAt() { return approvedAt; }

    /**
     * 승인한 관리자 식별자을(를) 반환한다.
     *
     * @return 승인한 관리자 식별자
     */
    public Long getApprovedBy() { return approvedBy; }
}
