package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.MemberRole;

public record ProjectMemberRequestDTO(Long developerId, MemberRole memberRole) {
}
