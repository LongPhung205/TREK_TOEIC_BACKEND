package com.phungvanlong.trektoeic.classroom.repository;

import com.phungvanlong.trektoeic.classroom.entity.CampusEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CampusRepository extends JpaRepository<CampusEntity, Long> {

    Optional<CampusEntity> findByCodeAndIsDeletedFalse(String code);

    boolean existsByCodeAndIsDeletedFalse(String code);

    boolean existsByCodeAndIdNotAndIsDeletedFalse(String code, Long id);

    List<CampusEntity> findByIsDeletedFalseOrderByNameAsc();

    List<CampusEntity> findByIsDeletedFalseAndStatusOrderByNameAsc(String status);
}

