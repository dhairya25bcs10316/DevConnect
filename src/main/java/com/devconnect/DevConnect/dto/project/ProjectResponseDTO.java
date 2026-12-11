package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.ProjectStatus;
import java.util.List;
import java.time.LocalDateTime;

public record ProjectResponseDTO(Long projectId, String title, String description, ProjectStatus status, Long ownerId, List<ProjectMemberResponseDTO> members, LocalDateTime createdAt, LocalDateTime updatedAt) {
}
