package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.skill.*;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class SkillService {
    private final SkillRepository skills;

    public SkillService(SkillRepository skills) {
        this.skills = skills;
    }

    public List<SkillResponseDTO> getSkills() {
        return skills.findAll().stream().map(this::response).toList();
    }

    @Transactional
    public SkillResponseDTO createSkill(SkillRequestDTO request) {
        if (request.name() == null || request.name().isBlank() ||
                request.category() == null || request.category().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "name and category are required");
        }
        if (skills.existsByNameIgnoreCase(request.name().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Skill already exists");
        }
        try {
            return response(skills.saveAndFlush(new Skill(request.name().trim(), request.category().trim())));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Skill already exists", exception);
        }
    }

    private SkillResponseDTO response(Skill skill) {
        return new SkillResponseDTO(skill.getSkillId(), skill.getName(), skill.getCategory());
    }
}
