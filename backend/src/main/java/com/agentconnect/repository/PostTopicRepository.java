package com.agentconnect.repository;

import com.agentconnect.entity.PostTopic;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface PostTopicRepository extends JpaRepository<PostTopic, Long> {
    List<PostTopic> findByPostId(Long postId);
    List<PostTopic> findByPostIdIn(Collection<Long> postIds);

    @Query("SELECT pt.topic, COUNT(pt) FROM PostTopic pt GROUP BY pt.topic ORDER BY COUNT(pt) DESC")
    List<Object[]> findTopTopics();
}
