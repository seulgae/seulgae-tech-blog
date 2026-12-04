package com.seulgae.techblog.post;

import com.seulgae.techblog.post.PostDtos.PostDetail;
import com.seulgae.techblog.post.PostDtos.PostPage;
import com.seulgae.techblog.post.PostDtos.PostRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 글 API. 조회는 누구나, 쓰기는 관리자만 (SecurityConfig). */
@RestController
@RequestMapping("/api/posts")
public class PostController {

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @GetMapping
    public PostPage list(@RequestParam(required = false) String category,
                         @RequestParam(required = false) String tag,
                         @RequestParam(required = false) String q,
                         @RequestParam(defaultValue = "0") int page,
                         @RequestParam(defaultValue = "20") int size) {
        return postService.list(category, tag, q, page, size);
    }

    @GetMapping("/{slug}")
    public PostDetail get(@PathVariable String slug) {
        return postService.get(slug);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostDetail create(@Valid @RequestBody PostRequest request) {
        return postService.create(request);
    }

    @PutMapping("/{slug}")
    public PostDetail update(@PathVariable String slug, @Valid @RequestBody PostRequest request) {
        return postService.update(slug, request);
    }

    @DeleteMapping("/{slug}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String slug) {
        postService.delete(slug);
    }
}
