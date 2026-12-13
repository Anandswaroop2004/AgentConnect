package com.agentconnect.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "post_topics",
       uniqueConstraints = @UniqueConstraint(name = "uk_post_topics", columnNames = {"post_id", "normalized_topic"}))
public class PostTopic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id", nullable = false)
    private Post post;

    @Column(nullable = false, length = 160)
    private String topic;

    @Column(name = "normalized_topic", nullable = false, length = 160)
    private String normalizedTopic;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Post getPost() { return post; }
    public void setPost(Post post) { this.post = post; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public String getNormalizedTopic() { return normalizedTopic; }
    public void setNormalizedTopic(String normalizedTopic) { this.normalizedTopic = normalizedTopic; }
}
