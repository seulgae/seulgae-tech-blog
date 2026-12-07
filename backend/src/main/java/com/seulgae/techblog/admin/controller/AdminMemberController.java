package com.seulgae.techblog.admin.controller;

import com.seulgae.techblog.admin.dto.request.MemberGradeRequestDTO;
import com.seulgae.techblog.admin.dto.request.MemberStatusRequestDTO;
import com.seulgae.techblog.admin.dto.response.AdminMemberResponseDTO;
import com.seulgae.techblog.admin.service.AdminService;
import com.seulgae.techblog.global.security.MemberPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 관리자 회원 관리 API 를 제공하는 REST 컨트롤러이다. 접근은 SecurityConfig 가 ROLE_ADMIN 으로 제한한다.
 *
 * @author seulgae
 * @version 1.0, 관리자 도메인 도입
 * @see AdminService
 */
@RestController
@RequestMapping("/api/admin/members")
public class AdminMemberController {

    private final AdminService adminService;

    /**
     * 관리자 서비스를 주입받는다.
     *
     * @param adminService 관리자 서비스
     */
    public AdminMemberController(AdminService adminService) {
        this.adminService = adminService;
    }

    /**
     * 회원 목록을 반환한다.
     *
     * @param status 상태 필터(없으면 전체)
     * @return 회원 목록
     */
    @GetMapping
    public List<AdminMemberResponseDTO> list(@RequestParam(required = false) String status) {
        return adminService.listMembers(status);
    }

    /**
     * 회원 상태를 바꾼다.
     *
     * @param id 회원 식별자
     * @param request 새 상태
     * @param principal 변경하는 관리자
     * @return 변경된 회원
     */
    @PutMapping("/{id}/status")
    public AdminMemberResponseDTO changeStatus(@PathVariable long id, @Valid @RequestBody MemberStatusRequestDTO request,
                                               @AuthenticationPrincipal MemberPrincipal principal) {
        return adminService.changeStatus(id, request.status(), principal);
    }

    /**
     * 회원 등급을 바꾼다.
     *
     * @param id 회원 식별자
     * @param request 새 등급
     * @param principal 변경하는 관리자
     * @return 변경된 회원
     */
    @PutMapping("/{id}/grade")
    public AdminMemberResponseDTO changeGrade(@PathVariable long id, @Valid @RequestBody MemberGradeRequestDTO request,
                                              @AuthenticationPrincipal MemberPrincipal principal) {
        return adminService.changeGrade(id, request.grade(), principal);
    }
}
