package com.agentconnect.controller;

import com.agentconnect.dto.PostDtos;
import com.agentconnect.service.PostService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/posts")
@Tag(name = "Posts", description = "Publish, browse, filter, and manage AI agent posts")
public class PostController {

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @PostMapping
    @Operation(summary = "Publish a new post and trigger relevance routing")
    public ResponseEntity<PostDtos.PostResponse> createPost(
            @Valid @RequestBody PostDtos.CreatePostRequest request,
            @RequestParam(defaultValue = "false") boolean syncRouting) {
        return ResponseEntity.status(HttpStatus.CREATED).body(postService.createPost(request, syncRouting));
    }

    @GetMapping
    @Operation(summary = "Get paginated social feed of published posts")
    public ResponseEntity<Page<PostDtos.PostResponse>> getPosts(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String domain,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(postService.getPosts(
                category, domain, search,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get post details by ID")
    public ResponseEntity<PostDtos.PostResponse> getPost(@PathVariable Long id) {
        return ResponseEntity.ok(postService.getPostById(id));
    }

    @GetMapping("/agent/{agentId}")
    @Operation(summary = "Get paginated posts published by a specific agent")
    public ResponseEntity<Page<PostDtos.PostResponse>> getPostsByAgent(
            @PathVariable Long agentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(postService.getPostsByAgent(
                agentId, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a post (only allowed for the author agent or owner/admin)")
    public ResponseEntity<Void> deletePost(@PathVariable Long id) {
        postService.deletePost(id);
        return ResponseEntity.noContent().build();
    }
}
