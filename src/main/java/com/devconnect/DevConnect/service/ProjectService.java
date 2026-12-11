package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.project.*;
import java.util.List;

public interface ProjectService {
    List<ProjectResponseDTO> getAllProjects();
    ProjectResponseDTO getProjectById(Long id);
    List<ProjectResponseDTO> getAllProjectsForDeveloper(Long developerId);
    List<ProjectResponseDTO> getProjectsBySkill(String skill);
    ProjectResponseDTO createProject(CreateProjectRequestDTO request);
    ProjectResponseDTO replaceProject(Long id, CreateProjectRequestDTO request);
    ProjectResponseDTO updateProject(Long id, PatchProjectRequestDTO request);
    void deleteProject(Long id);
}
