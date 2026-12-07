package com.seulgae.techblog.post.service;

import com.seulgae.techblog.post.dto.request.PostListRequestDTO;
import com.seulgae.techblog.post.dto.request.PostRequestDTO;
import com.seulgae.techblog.post.dto.response.PostDetailResponseDTO;
import com.seulgae.techblog.post.dto.response.PostPageResponseDTO;

/**
 * 글 목록·상세·작성·수정·삭제 기능을 정의한다.
 *
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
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
     * @return 글 상세
     */
    PostDetailResponseDTO get(String slug);

    /**
     * 새 글을 작성한다.
     *
     * @param request 글 내용
     * @return 작성한 글 상세
     */
    PostDetailResponseDTO create(PostRequestDTO request);

    /**
     * 글을 수정한다. 글 주소는 바꿀 수 없다.
     *
     * @param slug 수정할 글 주소
     * @param request 수정할 글 내용
     * @return 수정한 글 상세
     */
    PostDetailResponseDTO update(String slug, PostRequestDTO request);

    /**
     * 글을 삭제 처리한다.
     *
     * @param slug 삭제할 글 주소
     */
    void delete(String slug);
}
