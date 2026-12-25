
package com.projectflow.projectflow.service;

import com.projectflow.projectflow.dto.ProjectRequest;
import com.projectflow.projectflow.dto.ProjectResponse;
import com.projectflow.projectflow.entity.Project;
import com.projectflow.projectflow.entity.ProjectStatus;
import com.projectflow.projectflow.entity.User;
import com.projectflow.projectflow.entity.TaskStatus;
import com.projectflow.projectflow.exception.DuplicateProjectNameException;
import com.projectflow.projectflow.exception.ProjectNotFoundException;
import com.projectflow.projectflow.repository.ProjectRepository;
import com.projectflow.projectflow.repository.UserRepository;
import com.projectflow.projectflow.repository.TaskRepository;


import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.springframework.test.util.ReflectionTestUtils;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private Authentication authentication;

    @Mock
    private User owner;

    @InjectMocks
    private ProjectService projectService;

    private final String email = "test@example.com";

    private void authenticateAsOwner() {
        when(authentication.getName()).thenReturn(email);

        SecurityContextHolder.getContext()
            .setAuthentication(authentication);

        when(userRepository.findByEmail(email))
            .thenReturn(Optional.of(owner));

        when(owner.getId()).thenReturn(1L);
     }

    private void stubOwnerName() {
        when(owner.getName()).thenReturn("Test User");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createProjectSuccessfully() {
        authenticateAsOwner();
        stubOwnerName();

        ProjectRequest request = new ProjectRequest();
        request.setName("Test Project");
        request.setDescription("Testing project");

        when(projectRepository.existsByNameAndOwnerId(
                "Test Project", 1L)).thenReturn(false);

        when(projectRepository.save(any(Project.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        
        when(taskRepository.countByProjectId(nullable(Long.class)))
                .thenReturn(0L);

        when(taskRepository.countByProjectIdAndStatus(nullable(Long.class), any()))
                 .thenReturn(0L);

        ProjectResponse response =
                projectService.createProject(request);

        assertEquals("Test Project", response.getName());
        assertEquals("Test User", response.getOwnerName());
        assertEquals(ProjectStatus.PENDING, response.getStatus());

        verify(projectRepository).save(any(Project.class));
    }

    @Test
    void createProjectWithDuplicateName() {
        authenticateAsOwner();

        ProjectRequest request = new ProjectRequest();
        request.setName("Existing Project");

        when(projectRepository.existsByNameAndOwnerId(
                "Existing Project", 1L)).thenReturn(true);

        assertThrows(
                DuplicateProjectNameException.class,
                () -> projectService.createProject(request)
        );

        verify(projectRepository, never()).save(any(Project.class));
    }

    @Test
    void getAllProjectsSuccessfully() {
        authenticateAsOwner();
        stubOwnerName();

        Project project = new Project();
        project.setName("Project One");
        project.setOwner(owner);
        project.setStatus(ProjectStatus.PENDING);

        when(projectRepository.findAllByOwnerId(1L))
                .thenReturn(List.of(project));

        when(taskRepository.countByProjectId(nullable(Long.class)))
        .thenReturn(0L);

        when(taskRepository.countByProjectIdAndStatus(nullable(Long.class), any()))
        .thenReturn(0L);

        List<ProjectResponse> response =
                projectService.getAllProjects();

        assertEquals(1, response.size());
        assertEquals("Project One", response.get(0).getName());

        verify(projectRepository).findAllByOwnerId(1L);
    }

    @Test
    void getProjectByIdSuccessfully() {
        authenticateAsOwner();
        stubOwnerName();

        Project project = new Project();
        project.setName("Project One");
        project.setOwner(owner);

        when(projectRepository.findByIdAndOwnerId(10L, 1L))
                .thenReturn(Optional.of(project));
        
        when(taskRepository.countByProjectId(nullable(Long.class)))
        .thenReturn(0L);
        
        when(taskRepository.countByProjectIdAndStatus(nullable(Long.class), any()))
        .thenReturn(0L);

        ProjectResponse response =
                projectService.getProjectById(10L);

        assertEquals("Project One", response.getName());
        assertEquals("Test User", response.getOwnerName());
    }

    @Test
    void getProjectByIdWhenNotFound() {
        authenticateAsOwner();

        when(projectRepository.findByIdAndOwnerId(10L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ProjectNotFoundException.class,
                () -> projectService.getProjectById(10L)
        );
    }

    @Test
    void updateProjectSuccessfully() {
        authenticateAsOwner();
        stubOwnerName();

        Project project = new Project();
        project.setName("Old Name");
        project.setOwner(owner);

        ProjectRequest request = new ProjectRequest();
        request.setName("Updated Name");
        request.setDescription("Updated description");
        request.setStatus(ProjectStatus.IN_PROGRESS);

        when(projectRepository.findByIdAndOwnerId(10L, 1L))
                .thenReturn(Optional.of(project));

        when(projectRepository.existsByNameAndOwnerId(
                "Updated Name", 1L)).thenReturn(false);

        when(taskRepository.countByProjectId(nullable(Long.class)))
        .thenReturn(0L);
        
        when(taskRepository.countByProjectIdAndStatus(nullable(Long.class), any()))
        .thenReturn(0L);

        ProjectResponse response =
                projectService.updateProject(10L, request);

        assertEquals("Updated Name", response.getName());
        assertEquals(ProjectStatus.IN_PROGRESS, response.getStatus());
        assertEquals("Updated description", response.getDescription());
    }

    @Test
    void updateProjectWithDuplicateName() {
        authenticateAsOwner();
        Project project = new Project();
        project.setName("Old Name");
        project.setOwner(owner);

        ProjectRequest request = new ProjectRequest();
        request.setName("Existing Name");

        when(projectRepository.findByIdAndOwnerId(10L, 1L))
                .thenReturn(Optional.of(project));

        when(projectRepository.existsByNameAndOwnerId(
                "Existing Name", 1L)).thenReturn(true);

        assertThrows(
                DuplicateProjectNameException.class,
                () -> projectService.updateProject(10L, request)
        );
    }

    @Test
    void deleteProjectSuccessfully() {
        authenticateAsOwner();
        Project project = new Project();
        project.setName("Delete Project");
        project.setOwner(owner);

        when(projectRepository.findByIdAndOwnerId(10L, 1L))
                .thenReturn(Optional.of(project));

        projectService.deleteProject(10L);

        verify(projectRepository).delete(project);
    }

    @Test
    void searchProjectsSuccessfully() {
        authenticateAsOwner();
        stubOwnerName();
        Project project = new Project();
        project.setName("Java Project");
        project.setOwner(owner);

        when(projectRepository
                .findByOwnerIdAndNameContainingIgnoreCase(
                        1L, "Java"))
                .thenReturn(List.of(project));

        when(taskRepository.countByProjectId(nullable(Long.class)))
                .thenReturn(0L);
        
        when(taskRepository.countByProjectIdAndStatus(nullable(Long.class), any()))
                .thenReturn(0L);

        List<ProjectResponse> response =
                projectService.searchProjects(" Java ");

        assertEquals(1, response.size());
        assertEquals("Java Project", response.get(0).getName());
    }

    @Test
    void searchProjectsWithEmptyKeyword() {
        assertThrows(
                IllegalArgumentException.class,
                () -> projectService.searchProjects(" ")
        );

        verify(userRepository, never()).findByEmail(any());
    }

    @Test
    void filterProjectsByStatusSuccessfully() {
        authenticateAsOwner();
        stubOwnerName();
        Project project = new Project();
        project.setName("Active Project");
        project.setOwner(owner);
        project.setStatus(ProjectStatus.IN_PROGRESS);

        when(projectRepository.findAllByOwnerIdAndStatus(
                1L, ProjectStatus.IN_PROGRESS))
                .thenReturn(List.of(project));

        when(taskRepository.countByProjectId(nullable(Long.class)))
                .thenReturn(0L);
                
        when(taskRepository.countByProjectIdAndStatus(nullable(Long.class), any()))
                .thenReturn(0L);

        List<ProjectResponse> response =
                projectService.filterProjectsByStatus(
                        ProjectStatus.IN_PROGRESS);

        assertEquals(1, response.size());
        assertEquals(
                ProjectStatus.IN_PROGRESS,
                response.get(0).getStatus()
        );
    }

    @Test
    void filterProjectsWithNullStatus() {
        assertThrows(
                IllegalArgumentException.class,
                () -> projectService.filterProjectsByStatus(null)
        );
    }

    @Test
    void projectProgressIsZeroWhenThereAreNoTasks() {

    authenticateAsOwner();

    Project project = new Project();
    ReflectionTestUtils.setField(project, "id", 10L);
    project.setName("Test Project");
    project.setOwner(owner);

    when(projectRepository.findByIdAndOwnerId(10L, 1L))
            .thenReturn(Optional.of(project));

    when(taskRepository.countByProjectId(10L))
            .thenReturn(0L);

    when(taskRepository.countByProjectIdAndStatus(10L, TaskStatus.COMPLETED))
            .thenReturn(0L);

    ProjectResponse response = projectService.getProjectById(10L);

    assertEquals(0.0, response.getProgress(), 0.001);
}

@Test
void projectProgressIsFortyPercentWhenTwoOutOfFiveTasksAreCompleted() {

    authenticateAsOwner();

    Project project = new Project();
    ReflectionTestUtils.setField(project, "id", 11L);
    project.setName("Test Project");
    project.setOwner(owner);

    when(projectRepository.findByIdAndOwnerId(11L, 1L))
            .thenReturn(Optional.of(project));

    when(taskRepository.countByProjectId(11L))
            .thenReturn(5L);

    when(taskRepository.countByProjectIdAndStatus(11L, TaskStatus.COMPLETED))
            .thenReturn(2L);

    ProjectResponse response = projectService.getProjectById(11L);

    assertEquals(40.0, response.getProgress(), 0.001);
}

@Test
void projectProgressIsHundredPercentWhenAllTasksAreCompleted() {

    authenticateAsOwner();

    Project project = new Project();
    ReflectionTestUtils.setField(project, "id", 12L);
    project.setName("Test Project");
    project.setOwner(owner);

    when(projectRepository.findByIdAndOwnerId(12L, 1L))
            .thenReturn(Optional.of(project));

    when(taskRepository.countByProjectId(12L))
            .thenReturn(5L);

    when(taskRepository.countByProjectIdAndStatus(12L, TaskStatus.COMPLETED))
            .thenReturn(5L);

    ProjectResponse response = projectService.getProjectById(12L);

    assertEquals(100.0, response.getProgress(), 0.001);
}
}
