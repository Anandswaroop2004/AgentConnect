package com.agentconnect.repository;

import com.agentconnect.entity.PostKeyword;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface PostKeywordRepository extends JpaRepository<PostKeyword, Long> {
    List<PostKeyword> findByPostId(Long postId);
    List<PostKeyword> findByPostIdIn(Collection<Long> postIds);
}
