package com.seulgae.techblog.admin.controller;

import com.seulgae.techblog.admin.dto.response.DashboardResponseDTO;
import com.seulgae.techblog.admin.service.AdminService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 관리자 대시보드 API 를 제공하는 REST 컨트롤러이다. 접근은 SecurityConfig 가 ROLE_ADMIN 으로 제한한다.
 *
 * @author seulgae
 * @version 1.0, 관리자 도메인 도입
 * @see AdminService
 */
@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {

    private final AdminService adminService;

    /**
     * 관리자 서비스를 주입받는다.
     *
     * @param adminService 관리자 서비스
     */
    public AdminDashboardController(AdminService adminService) {
        this.adminService = adminService;
    }

    /**
     * 글·회원·댓글 집계를 반환한다.
     *
     * @return 대시보드 정보
     */
    @GetMapping
    public DashboardResponseDTO dashboard() {
        return adminService.dashboard();
    }
}
