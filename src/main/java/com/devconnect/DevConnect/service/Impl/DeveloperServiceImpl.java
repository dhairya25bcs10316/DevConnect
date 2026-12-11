package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.*;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class DeveloperServiceImpl implements DeveloperService {
    private final DeveloperRepository developers;
    private final SkillRepository skills;

    public DeveloperServiceImpl(DeveloperRepository developers, SkillRepository skills) {
        this.developers = developers;
        this.skills = skills;
    }

    @Override
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developers.findAll().stream().map(this::response).toList();
    }

    @Override
    public DeveloperResponseDTO getDeveloperByID(Long id) {
        return response(requireDeveloper(id));
    }

    @Override
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill) {
        return developers.findDevelopersBySkill(skill.trim()).stream().map(this::response).toList();
    }

    @Override
    @Transactional
    public DeveloperResponseDTO addDeveloper(CreateDeveloperRequestDTO request) {
        Developer developer = new Developer();
        apply(developer, request);
        return save(developer);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long id, CreateDeveloperRequestDTO request) {
        Developer developer = requireDeveloper(id);
        apply(developer, request);
        return save(developer);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long id, PatchDeveloperRequestDTO request) {
        Developer d = requireDeveloper(id);
        apply(d, new CreateDeveloperRequestDTO(
                request.name() == null ? d.getName() : request.name(),
                request.email() == null ? d.getEmail() : request.email(),
                request.phoneNumber() == null ? d.getPhoneNumber() : request.phoneNumber(),
                request.bio() == null ? d.getBio() : request.bio(),
                request.city() == null ? d.getCity() : request.city(),
                request.yearsOfExperience() == null ? d.getYearsOfExperience() : request.yearsOfExperience(),
                request.gitHubUrl() == null ? d.getGithubInURL() : request.gitHubUrl(),
                request.linkedInUrl() == null ? d.getLinkedInURL() : request.linkedInUrl(),
                request.skillIds() == null ? d.getSkills().stream().map(Skill::getSkillId).toList() : request.skillIds()));
        return save(d);
    }

    private Developer requireDeveloper(Long id) {
        return developers.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Developer not found"));
    }

    private void apply(Developer d, CreateDeveloperRequestDTO request) {
        requireText(request.name(), "name");
        requireText(request.email(), "email");
        requireText(request.phoneNumber(), "phoneNumber");
        requireText(request.bio(), "bio");
        if (request.yearsOfExperience() != null &&
                (!Double.isFinite(request.yearsOfExperience()) || request.yearsOfExperience() < 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "yearsOfExperience must be nonnegative");
        }
        String github = optionalText(request.gitHubUrl());
        String linkedin = optionalText(request.linkedInUrl());
        if (developers.existsConflict(d.getDeveloperId(), request.email().trim(),
                request.phoneNumber().trim(), github, linkedin)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email, phone number or profile URL already exists");
        }
        List<Long> ids = request.skillIds() == null ? List.of() : request.skillIds();
        if (ids.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "skillIds must contain positive IDs");
        }
        List<Skill> resolved = skills.findAllById(ids.stream().distinct().toList());
        if (resolved.size() != ids.stream().distinct().count()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Skill not found");
        }
        d.setName(request.name().trim());
        d.setEmail(request.email().trim());
        d.setPhoneNumber(request.phoneNumber().trim());
        d.setBio(request.bio());
        d.setCity(request.city());
        d.setYearsOfExperience(request.yearsOfExperience());
        d.setGithubInURL(github);
        d.setLinkedInURL(linkedin);
        d.setSkills(resolved);
    }

    private void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " is required");
        }
    }

    private String optionalText(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private DeveloperResponseDTO save(Developer developer) {
        try {
            return response(developers.saveAndFlush(developer));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Developer conflicts with existing data", exception);
        }
    }

    private DeveloperResponseDTO response(Developer d) {
        return new DeveloperResponseDTO(d.getDeveloperId(), d.getName(), d.getEmail(), d.getPhoneNumber(),
                d.getBio(), d.getCity(), d.getYearsOfExperience(), d.getGithubInURL(), d.getLinkedInURL(),
                d.getSkills().stream().map(Skill::getSkillId).toList(), d.getCreatedAt(), d.getUpdatedAt());
    }
}
