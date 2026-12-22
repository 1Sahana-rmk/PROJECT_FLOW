package com.projectflow.projectflow.repository;

import com.projectflow.projectflow.entity.ActivityLog;
import com.projectflow.projectflow.entity.Project;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {

    List<ActivityLog> findByProjectOrderByCreatedAtDesc(Project project);
}