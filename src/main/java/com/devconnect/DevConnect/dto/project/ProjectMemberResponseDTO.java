package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.MemberRole;
import java.time.LocalDateTime;

public record ProjectMemberResponseDTO(Long developerId, MemberRole memberRole, LocalDateTime joinedAt) {
}
