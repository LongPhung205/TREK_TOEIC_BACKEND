package com.phungvanlong.trektoeic.account.repository;

import com.phungvanlong.trektoeic.account.entity.TeacherProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TeacherProfileRepository extends JpaRepository<TeacherProfile, Long> {
    Optional<TeacherProfile> findByTeacherCode(String teacherCode);
    boolean existsByTeacherCode(String teacherCode);
}

