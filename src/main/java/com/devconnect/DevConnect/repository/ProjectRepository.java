package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {
    @Query("""
            select distinct p from Project p left join p.members m
            where p.owner.developerId = :developerId or m.developer.developerId = :developerId
            """)
    List<Project> findProjectsByDeveloper(@Param("developerId") Long developerId);

    @Query("""
            select distinct p from Project p left join p.owner.skills os
            left join p.members m left join m.developer.skills ms
            where lower(os.name) = lower(:skill) or lower(ms.name) = lower(:skill)
            """)
    List<Project> findProjectsBySkill(@Param("skill") String skill);
}
