package com.seulgae.techblog.post.service;

import com.seulgae.techblog.global.security.MemberPrincipal;
import com.seulgae.techblog.post.dto.request.PostListRequestDTO;
import com.seulgae.techblog.post.dto.request.PostRequestDTO;
import com.seulgae.techblog.post.dto.response.PostDetailResponseDTO;
import com.seulgae.techblog.post.dto.response.PostPageResponseDTO;

/**
 * 글 목록·상세·작성·수정·삭제 기능을 정의한다.
 *
 * @author seulgae
 * @version 1.1, 작성자 기록과 등급별 수정 권한 추가
 * @see "None"
 */
public interface PostService {

    /**
     * 조건에 맞는 삭제되지 않은 글을 최신순으로 한 페이지 조회한다.
     *
     * @param request 카테고리·태그·검색어·페이지 조건
     * @return 글 목록 페이지
     */
    PostPageResponseDTO list(PostListRequestDTO request);

    /**
     * 글 상세와 이전·다음 글을 조회한다.
     *
     * @param slug 글 주소
     * @param principal 로그인한 회원(비로그인이면 null)
     * @return 글 상세(수정 가능 여부 포함)
     */
    PostDetailResponseDTO get(String slug, MemberPrincipal principal);

    /**
     * 새 글을 작성한다.
     *
     * @param request 글 내용
     * @param principal 작성하는 회원
     * @return 작성한 글 상세
     */
    PostDetailResponseDTO create(PostRequestDTO request, MemberPrincipal principal);

    /**
     * 글을 수정한다. 글 주소는 바꿀 수 없다.
     *
     * @param slug 수정할 글 주소
     * @param request 수정할 글 내용
     * @param principal 수정하는 회원
     * @return 수정한 글 상세
     */
    PostDetailResponseDTO update(String slug, PostRequestDTO request, MemberPrincipal principal);

    /**
     * 글을 삭제 처리한다.
     *
     * @param slug 삭제할 글 주소
     * @param principal 삭제하는 회원
     */
    void delete(String slug, MemberPrincipal principal);
}
