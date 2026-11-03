package com.phungvanlong.trektoeic.account.repository;

import com.phungvanlong.trektoeic.account.entity.StudentProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {
}

