package com.seulgae.techblog.comment.service.impl;

import com.seulgae.techblog.comment.dto.request.CommentRequestDTO;
import com.seulgae.techblog.comment.dto.response.CommentResponseDTO;
import com.seulgae.techblog.comment.repository.Comment;
import com.seulgae.techblog.comment.repository.CommentRepository;
import com.seulgae.techblog.comment.service.CommentResponseAssembler;
import com.seulgae.techblog.comment.service.CommentService;
import com.seulgae.techblog.global.exception.ApiException;
import com.seulgae.techblog.global.security.MemberPrincipal;
import com.seulgae.techblog.member.repository.Member;
import com.seulgae.techblog.member.repository.MemberGrade;
import com.seulgae.techblog.member.repository.MemberRepository;
import com.seulgae.techblog.post.repository.Post;
import com.seulgae.techblog.post.repository.PostRepository;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 댓글 업무 규칙(한 단계 답글, 본인·관리자 권한, 삭제 표시)을 처리한다.
 *
 * @author seulgae
 * @version 1.0, 댓글 서비스 도입
 * @see CommentService
 */
@Service
public class CommentServiceImpl implements CommentService {

    static final int MAX_PAGE_SIZE = 100;
    private static final String NO_LOGIN = "로그인이 필요합니다.";

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final MemberRepository memberRepository;
    private final Clock clock;

    /**
     * 댓글 처리에 필요한 저장소와 시계를 주입받는다.
     *
     * @param commentRepository 댓글 저장소
     * @param postRepository 글 저장소
     * @param memberRepository 회원 저장소(작성자 이름과 현재 등급 확인)
     * @param clock 시간 기준
     */
    public CommentServiceImpl(CommentRepository commentRepository, PostRepository postRepository,
                              MemberRepository memberRepository, Clock clock) {
        this.commentRepository = commentRepository;
        this.postRepository = postRepository;
        this.memberRepository = memberRepository;
        this.clock = clock;
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public List<CommentResponseDTO> list(String slug, MemberPrincipal principal) {
        Post post = findLive(slug);
        List<Comment> all = commentRepository.findByPostIdOrderByCreatedAtAscIdAsc(post.getId());
        Map<Long, String> names = authorNames(all);
        Long viewerId = principal == null ? null : principal.id();

        Map<Long, List<Comment>> repliesByParent = new HashMap<>();
        for (Comment c : all) {
            if (c.getParentId() != null && !c.isDeleted()) {
                repliesByParent.computeIfAbsent(c.getParentId(), k -> new ArrayList<>()).add(c);
            }
        }
        List<CommentResponseDTO> result = new ArrayList<>();
        for (Comment top : all) {
            if (top.getParentId() != null) {
                continue;
            }
            List<Comment> replies = repliesByParent.getOrDefault(top.getId(), List.of());
            if (top.isDeleted() && replies.isEmpty()) {
                continue;
            }
            List<CommentResponseDTO> replyDtos = replies.stream()
                    .map(r -> toDto(r, names, viewerId, List.of())).toList();
            result.add(toDto(top, names, viewerId, replyDtos));
        }
        return result;
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public CommentResponseDTO create(String slug, CommentRequestDTO request, MemberPrincipal principal) {
        Post post = findLive(slug);
        Member author = currentMember(principal);
        if (request.parentId() != null) {
            Comment parent = commentRepository.findById(request.parentId())
                    .filter(c -> c.getPostId().equals(post.getId()))
                    .orElseThrow(() -> ApiException.notFound("부모 댓글을 찾을 수 없습니다."));
            if (parent.getParentId() != null) {
                throw ApiException.badRequest("답글에는 답글을 달 수 없습니다.");
            }
            if (parent.isDeleted()) {
                throw ApiException.badRequest("삭제된 댓글에는 답글을 달 수 없습니다.");
            }
        }
        Comment saved = commentRepository.save(new Comment(post.getId(), request.parentId(), author.getId(),
                request.body().strip(), OffsetDateTime.now(clock)));
        return CommentResponseAssembler.toResponse(saved, author.getName(), true, List.of());
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public CommentResponseDTO update(String slug, long id, CommentRequestDTO request, MemberPrincipal principal) {
        Post post = findLive(slug);
        Member member = currentMember(principal);
        Comment comment = findLiveComment(post, id);
        if (!comment.getAuthorId().equals(member.getId())) {
            throw ApiException.forbidden("본인 댓글만 수정할 수 있습니다.");
        }
        comment.edit(request.body().strip(), OffsetDateTime.now(clock));
        return CommentResponseAssembler.toResponse(comment, member.getName(), true, List.of());
    }

    /** {@inheritDoc} */
    @Override
    @Transactional
    public void delete(String slug, long id, MemberPrincipal principal) {
        Post post = findLive(slug);
        Member member = currentMember(principal);
        Comment comment = findLiveComment(post, id);
        boolean mine = comment.getAuthorId().equals(member.getId());
        if (!mine && member.getGrade() != MemberGrade.ADMIN) {
            throw ApiException.forbidden("본인 댓글만 삭제할 수 있습니다.");
        }
        comment.markDeleted(OffsetDateTime.now(clock));
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public Page<CommentResponseDTO> listForAdmin(int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Page<Comment> result = commentRepository.findByDeletedAtIsNullOrderByCreatedAtDescIdDesc(
                PageRequest.of(Math.max(page, 0), safeSize));
        Map<Long, String> names = authorNames(result.getContent());
        return result.map(c -> toDto(c, names, null, List.of()));
    }

    private static CommentResponseDTO toDto(Comment comment, Map<Long, String> names, Long viewerId,
                                            List<CommentResponseDTO> replies) {
        boolean mine = viewerId != null && viewerId.equals(comment.getAuthorId());
        return CommentResponseAssembler.toResponse(comment, names.getOrDefault(comment.getAuthorId(), ""), mine, replies);
    }

    private Map<Long, String> authorNames(List<Comment> comments) {
        Set<Long> authorIds = comments.stream().map(Comment::getAuthorId).collect(Collectors.toSet());
        Map<Long, String> names = new LinkedHashMap<>();
        for (Member m : memberRepository.findAllById(authorIds)) {
            names.put(m.getId(), m.getName());
        }
        return names;
    }

    private Member currentMember(MemberPrincipal principal) {
        if (principal == null) {
            throw ApiException.forbidden(NO_LOGIN);
        }
        return memberRepository.findById(principal.id()).orElseThrow(() -> ApiException.forbidden(NO_LOGIN));
    }

    private Post findLive(String slug) {
        return postRepository.findBySlug(slug)
                .filter(post -> !post.isDeleted())
                .orElseThrow(() -> ApiException.notFound("글을 찾을 수 없습니다: " + slug));
    }

    private Comment findLiveComment(Post post, long id) {
        return commentRepository.findById(id)
                .filter(c -> c.getPostId().equals(post.getId()) && !c.isDeleted())
                .orElseThrow(() -> ApiException.notFound("댓글을 찾을 수 없습니다."));
    }
}
