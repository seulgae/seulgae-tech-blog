package com.seulgae.techblog.admin.controller;

import com.seulgae.techblog.admin.dto.response.AdminPageResponseDTO;
import com.seulgae.techblog.admin.dto.response.AdminPostResponseDTO;
import com.seulgae.techblog.admin.service.AdminService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 관리자 글 관리 API 를 제공하는 REST 컨트롤러이다. 접근은 SecurityConfig 가 ROLE_ADMIN 으로 제한한다.
 *
 * @author seulgae
 * @version 1.0, 관리자 도메인 도입
 * @see AdminService
 */
@RestController
@RequestMapping("/api/admin/posts")
public class AdminPostController {

    private final AdminService adminService;

    /**
     * 관리자 서비스를 주입받는다.
     *
     * @param adminService 관리자 서비스
     */
    public AdminPostController(AdminService adminService) {
        this.adminService = adminService;
    }

    /**
     * 글 목록을 반환한다.
     *
     * @param includeDeleted 삭제된 글까지 포함하면 true
     * @param page 0부터 시작하는 쪽 번호
     * @param size 쪽 크기
     * @return 글 페이지
     */
    @GetMapping
    public AdminPageResponseDTO<AdminPostResponseDTO> list(@RequestParam(defaultValue = "false") boolean includeDeleted,
                                                           @RequestParam(defaultValue = "0") int page,
                                                           @RequestParam(defaultValue = "20") int size) {
        return adminService.listPosts(includeDeleted, page, size);
    }

    /**
     * 삭제된 글을 되살린다.
     *
     * @param slug 글 주소
     * @return 되살린 글
     */
    @PostMapping("/{slug}/restore")
    public AdminPostResponseDTO restore(@PathVariable String slug) {
        return adminService.restorePost(slug);
    }

    /**
     * 글을 삭제 처리한다.
     *
     * @param slug 글 주소
     */
    @DeleteMapping("/{slug}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String slug) {
        adminService.deletePost(slug);
    }
}
