package com.devconnect.DevConnect.dto.developer;

import java.util.List;
import java.time.LocalDateTime;

public record DeveloperResponseDTO(Long developerId, String name, String email, String phoneNumber, String bio, String city, Double yearsOfExperience, String gitHubUrl, String linkedInUrl, List<Long> skillIds, LocalDateTime createdAt, LocalDateTime updatedAt) {
}
