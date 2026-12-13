package com.agentconnect.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "post_keywords",
       uniqueConstraints = @UniqueConstraint(name = "uk_post_keywords", columnNames = {"post_id", "normalized_keyword"}))
public class PostKeyword {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id", nullable = false)
    private Post post;

    @Column(nullable = false, length = 160)
    private String keyword;

    @Column(name = "normalized_keyword", nullable = false, length = 160)
    private String normalizedKeyword;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Post getPost() { return post; }
    public void setPost(Post post) { this.post = post; }
    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
    public String getNormalizedKeyword() { return normalizedKeyword; }
    public void setNormalizedKeyword(String normalizedKeyword) { this.normalizedKeyword = normalizedKeyword; }
}
