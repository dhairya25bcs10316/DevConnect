package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.service.DeveloperService;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class ProjectServiceImpl implements ProjectService {
    private final DeveloperService developerService;
    private final Map<Long, Project> projectStore = new ConcurrentHashMap<>();
    private final AtomicLong idCounter = new AtomicLong(1);

    public ProjectServiceImpl(DeveloperService developerService) {
        this.developerService = developerService;
    }

    @Override
    public List<Project> getAllProjects() {
        return List.copyOf(projectStore.values());
    }

    @Override
    public List<Project> getAllProjectsForDeveloper(Long developerId) {
        return projectStore.values().stream()
                .filter(project -> developerId.equals(project.developerId()))
                .toList();
    }

    @Override
    public Project createProject(Project project) {
        validateProject(project.developerId(), project.title());
        Long id = idCounter.getAndIncrement();
        Project created = new Project(id, project.developerId(), project.title(), project.description());
        projectStore.put(id, created);
        return created;
    }

    @Override
    public Project replaceProject(Long id, Project project) {
        Project updated = projectStore.computeIfPresent(id, (projectId, current) -> {
            validateProject(project.developerId(), project.title());
            return new Project(projectId, project.developerId(), project.title(), project.description());
        });
        return requireExistingProject(updated);
    }

    @Override
    public Project updateProject(Long id, Project changes) {
        Project updated = projectStore.computeIfPresent(id, (projectId, current) -> {
            Long developerId = changes.developerId() == null ? current.developerId() : changes.developerId();
            String title = changes.title() == null ? current.title() : changes.title();
            String description = changes.description() == null ? current.description() : changes.description();
            validateProject(developerId, title);
            return new Project(projectId, developerId, title, description);
        });
        return requireExistingProject(updated);
    }

    @Override
    public void deleteProject(Long id) {
        requireExistingProject(projectStore.remove(id));
    }

    private void validateProject(Long developerId, String title) {
        if (developerId == null || developerId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A positive developerId is required");
        }
        if (title == null || title.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A project title is required");
        }
        if (developerService.getDeveloperByID(developerId) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Developer not found");
        }
    }

    private Project requireExistingProject(Project project) {
        if (project == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found");
        }
        return project;
    }
}
