package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Developer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface DeveloperRepository extends JpaRepository<Developer, Long> {
    @Query("select distinct d from Developer d join d.skills s where lower(s.name) = lower(:skill)")
    List<Developer> findDevelopersBySkill(@Param("skill") String skill);

    @Query("""
            select count(d) > 0 from Developer d
            where (:id is null or d.developerId <> :id)
            and (lower(d.email) = lower(:email) or d.phoneNumber = :phone
            or (:github is not null and d.githubInURL = :github)
            or (:linkedin is not null and d.linkedInURL = :linkedin))
            """)
    boolean existsConflict(@Param("id") Long id, @Param("email") String email,
                           @Param("phone") String phone, @Param("github") String github,
                           @Param("linkedin") String linkedin);
}
