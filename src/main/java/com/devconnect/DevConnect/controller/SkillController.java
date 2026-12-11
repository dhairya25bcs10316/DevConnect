package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.skill.*;
import com.devconnect.DevConnect.service.SkillService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/skills")
public class SkillController {
    private final SkillService skillService;

    public SkillController(SkillService skillService) {
        this.skillService = skillService;
    }

    @GetMapping
    public List<SkillResponseDTO> getSkills() {
        return skillService.getSkills();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SkillResponseDTO createSkill(@RequestBody SkillRequestDTO request) {
        return skillService.createSkill(request);
    }
}
