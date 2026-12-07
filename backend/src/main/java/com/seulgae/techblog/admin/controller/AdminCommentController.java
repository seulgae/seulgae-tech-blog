package com.seulgae.techblog.admin.controller;

import com.seulgae.techblog.admin.dto.response.AdminCommentResponseDTO;
import com.seulgae.techblog.admin.dto.response.AdminPageResponseDTO;
import com.seulgae.techblog.admin.service.AdminService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 관리자 댓글 관리 API 를 제공하는 REST 컨트롤러이다. 접근은 SecurityConfig 가 ROLE_ADMIN 으로 제한한다.
 *
 * @author seulgae
 * @version 1.0, 관리자 도메인 도입
 * @see AdminService
 */
@RestController
@RequestMapping("/api/admin/comments")
public class AdminCommentController {

    private final AdminService adminService;

    /**
     * 관리자 서비스를 주입받는다.
     *
     * @param adminService 관리자 서비스
     */
    public AdminCommentController(AdminService adminService) {
        this.adminService = adminService;
    }

    /**
     * 삭제되지 않은 댓글을 최신순으로 반환한다.
     *
     * @param page 0부터 시작하는 쪽 번호
     * @param size 쪽 크기
     * @return 댓글 페이지
     */
    @GetMapping
    public AdminPageResponseDTO<AdminCommentResponseDTO> list(@RequestParam(defaultValue = "0") int page,
                                                              @RequestParam(defaultValue = "20") int size) {
        return adminService.listComments(page, size);
    }

    /**
     * 댓글을 삭제 처리한다.
     *
     * @param id 댓글 식별자
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        adminService.deleteComment(id);
    }
}
