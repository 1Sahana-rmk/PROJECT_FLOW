
package com.projectflow.projectflow.service;

import com.projectflow.projectflow.dto.ProjectRequest;
import com.projectflow.projectflow.dto.ProjectResponse;
import com.projectflow.projectflow.entity.Project;
import com.projectflow.projectflow.entity.ProjectStatus;
import com.projectflow.projectflow.entity.User;
import com.projectflow.projectflow.exception.DuplicateProjectNameException;
import com.projectflow.projectflow.exception.ProjectNotFoundException;
import com.projectflow.projectflow.repository.ProjectRepository;
import com.projectflow.projectflow.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private Authentication authentication;

    @Mock
    private User owner;

    @InjectMocks
    private ProjectService projectService;

    private final String email = "test@example.com";

    @BeforeEach
void setUp() {
    lenient().when(authentication.getName()).thenReturn(email);

    SecurityContextHolder.getContext()
            .setAuthentication(authentication);

    lenient().when(userRepository.findByEmail(email))
            .thenReturn(Optional.of(owner));

    lenient().when(owner.getId()).thenReturn(1L);
    lenient().when(owner.getName()).thenReturn("Test User");
}

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createProjectSuccessfully() {
        ProjectRequest request = new ProjectRequest();
        request.setName("Test Project");
        request.setDescription("Testing project");

        when(projectRepository.existsByNameAndOwnerId(
                "Test Project", 1L)).thenReturn(false);

        when(projectRepository.save(any(Project.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProjectResponse response =
                projectService.createProject(request);

        assertEquals("Test Project", response.getName());
        assertEquals("Test User", response.getOwnerName());
        assertEquals(ProjectStatus.PENDING, response.getStatus());

        verify(projectRepository).save(any(Project.class));
    }

    @Test
    void createProjectWithDuplicateName() {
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
        Project project = new Project();
        project.setName("Project One");
        project.setOwner(owner);
        project.setStatus(ProjectStatus.PENDING);

        when(projectRepository.findAllByOwnerId(1L))
                .thenReturn(List.of(project));

        List<ProjectResponse> response =
                projectService.getAllProjects();

        assertEquals(1, response.size());
        assertEquals("Project One", response.get(0).getName());

        verify(projectRepository).findAllByOwnerId(1L);
    }

    @Test
    void getProjectByIdSuccessfully() {
        Project project = new Project();
        project.setName("Project One");
        project.setOwner(owner);

        when(projectRepository.findByIdAndOwnerId(10L, 1L))
                .thenReturn(Optional.of(project));

        ProjectResponse response =
                projectService.getProjectById(10L);

        assertEquals("Project One", response.getName());
        assertEquals("Test User", response.getOwnerName());
    }

    @Test
    void getProjectByIdWhenNotFound() {
        when(projectRepository.findByIdAndOwnerId(10L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ProjectNotFoundException.class,
                () -> projectService.getProjectById(10L)
        );
    }

    @Test
    void updateProjectSuccessfully() {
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

        ProjectResponse response =
                projectService.updateProject(10L, request);

        assertEquals("Updated Name", response.getName());
        assertEquals(ProjectStatus.IN_PROGRESS, response.getStatus());
        assertEquals("Updated description", response.getDescription());
    }

    @Test
    void updateProjectWithDuplicateName() {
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
        Project project = new Project();
        project.setName("Java Project");
        project.setOwner(owner);

        when(projectRepository
                .findByOwnerIdAndNameContainingIgnoreCase(
                        1L, "Java"))
                .thenReturn(List.of(project));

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
        Project project = new Project();
        project.setName("Active Project");
        project.setOwner(owner);
        project.setStatus(ProjectStatus.IN_PROGRESS);

        when(projectRepository.findAllByOwnerIdAndStatus(
                1L, ProjectStatus.IN_PROGRESS))
                .thenReturn(List.of(project));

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
}
