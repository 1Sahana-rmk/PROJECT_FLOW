package com.projectflow.projectflow.repository;

import com.projectflow.projectflow.entity.TeamMember;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TeamMemberRepository extends JpaRepository<TeamMember, Long> {

    List<TeamMember> findAllByProjectId(Long projectId);

    boolean existsByProjectIdAndUserId(Long projectId, Long userId);

    Optional<TeamMember> findByProjectIdAndUserId(Long projectId, Long userId);

    long countByProjectId(Long projectId);

    Optional<TeamMember> findByIdAndProjectId(Long id, Long projectId);
}