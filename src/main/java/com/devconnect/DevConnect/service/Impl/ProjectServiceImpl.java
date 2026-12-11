package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.*;
import com.devconnect.DevConnect.model.*;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ProjectServiceImpl implements ProjectService {
    private final ProjectRepository projects;
    private final DeveloperRepository developers;

    public ProjectServiceImpl(ProjectRepository projects, DeveloperRepository developers) {
        this.projects = projects;
        this.developers = developers;
    }

    @Override
    public List<ProjectResponseDTO> getAllProjects() {
        return projects.findAll().stream().map(this::response).toList();
    }

    @Override
    public ProjectResponseDTO getProjectById(Long id) {
        return response(requireProject(id));
    }

    @Override
    public List<ProjectResponseDTO> getAllProjectsForDeveloper(Long developerId) {
        requireDeveloper(developerId);
        return projects.findProjectsByDeveloper(developerId).stream().map(this::response).toList();
    }

    @Override
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        return projects.findProjectsBySkill(skill.trim()).stream().map(this::response).toList();
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO request) {
        Project project = new Project();
        apply(project, request, true);
        return response(projects.saveAndFlush(project));
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long id, CreateProjectRequestDTO request) {
        Project project = requireProject(id);
        apply(project, request, true);
        return response(projects.saveAndFlush(project));
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long id, PatchProjectRequestDTO request) {
        Project p = requireProject(id);
        apply(p, new CreateProjectRequestDTO(
                request.title() == null ? p.getTitle() : request.title(),
                request.description() == null ? p.getDescription() : request.description(),
                request.status() == null ? p.getStatus() : request.status(),
                request.ownerId() == null ? p.getOwner().getDeveloperId() : request.ownerId(),
                request.members()), request.members() != null);
        return response(projects.saveAndFlush(p));
    }

    @Override
    @Transactional
    public void deleteProject(Long id) {
        projects.delete(requireProject(id));
    }

    private Project requireProject(Long id) {
        return projects.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
    }

    private Developer requireDeveloper(Long id) {
        if (id == null || id <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A positive developer ID is required");
        }
        return developers.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Developer not found"));
    }

    private void apply(Project p, CreateProjectRequestDTO request, boolean replaceMembers) {
        if (request.title() == null || request.title().isBlank() ||
                request.description() == null || request.description().isBlank() || request.status() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "title, description and status are required");
        }
        Developer owner = requireDeveloper(request.ownerId());
        if (replaceMembers) {
            List<ProjectMemberRequestDTO> requested = request.members() == null ? List.of() : request.members();
            Set<Long> seen = new HashSet<>();
            List<ProjectMember> resolved = new ArrayList<>();
            for (ProjectMemberRequestDTO member : requested) {
                if (member == null || member.memberRole() == null) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Each member needs developerId and memberRole");
                }
                Developer developer = requireDeveloper(member.developerId());
                if (!seen.add(member.developerId())) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Duplicate project member");
                }
                ProjectMember existing = p.getMembers().stream()
                        .filter(m -> m.getDeveloper().getDeveloperId().equals(member.developerId()))
                        .findFirst().orElseGet(ProjectMember::new);
                existing.setProject(p);
                existing.setDeveloper(developer);
                existing.setMemberRole(member.memberRole());
                resolved.add(existing);
            }
            p.getMembers().removeIf(member -> !resolved.contains(member));
            for (ProjectMember member : resolved) {
                if (!p.getMembers().contains(member)) {
                    p.getMembers().add(member);
                }
            }
        }
        p.setTitle(request.title().trim());
        p.setDescription(request.description());
        p.setStatus(request.status());
        p.setOwner(owner);
    }

    private ProjectResponseDTO response(Project p) {
        List<ProjectMemberResponseDTO> members = p.getMembers().stream()
                .map(m -> new ProjectMemberResponseDTO(m.getDeveloper().getDeveloperId(), m.getMemberRole(), m.getJoinedAt()))
                .toList();
        return new ProjectResponseDTO(p.getProjectId(), p.getTitle(), p.getDescription(), p.getStatus(),
                p.getOwner().getDeveloperId(), members, p.getCreatedAt(), p.getUpdatedAt());
    }
}
