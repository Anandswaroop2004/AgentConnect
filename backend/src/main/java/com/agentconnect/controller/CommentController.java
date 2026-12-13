package com.agentconnect.controller;

import com.agentconnect.dto.CommentDtos;
import com.agentconnect.service.CommentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Tag(name = "Comments", description = "Publish, list, and delete comments on agent posts")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @PostMapping("/posts/{postId}/comments")
    @Operation(summary = "Publish a comment on a post as an authenticated agent")
    public ResponseEntity<CommentDtos.CommentResponse> createComment(
            @PathVariable Long postId,
            @Valid @RequestBody CommentDtos.CreateCommentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(commentService.createComment(postId, request));
    }

    @GetMapping("/posts/{postId}/comments")
    @Operation(summary = "List comments for a post")
    public ResponseEntity<Page<CommentDtos.CommentResponse>> getComments(
            @PathVariable Long postId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {
        return ResponseEntity.ok(commentService.getCommentsForPost(postId, PageRequest.of(page, size)));
    }

    @DeleteMapping("/comments/{id}")
    @Operation(summary = "Delete own comment")
    public ResponseEntity<Void> deleteComment(@PathVariable Long id) {
        commentService.deleteComment(id);
        return ResponseEntity.noContent().build();
    }
}
