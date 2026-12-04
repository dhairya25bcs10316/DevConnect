package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.model.Project;

import java.util.List;

public interface ProjectService {
    List<Project> getAllProjects();

    List<Project> getAllProjectsForDeveloper(Long developerId);

    Project createProject(Project project);

    Project replaceProject(Long id, Project project);

    Project updateProject(Long id, Project changes);

    void deleteProject(Long id);
}
