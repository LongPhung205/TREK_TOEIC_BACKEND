package com.phungvanlong.trektoeic.classroom.repository;

import com.phungvanlong.trektoeic.classroom.entity.Classroom;
import com.phungvanlong.trektoeic.classroom.enums.Campus;
import com.phungvanlong.trektoeic.classroom.enums.ClassroomStatus;
import com.phungvanlong.trektoeic.classroom.enums.RoomType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClassroomRepository extends JpaRepository<Classroom, Long>, JpaSpecificationExecutor<Classroom> {

    Optional<Classroom> findByCodeAndIsDeletedFalse(String code);

    boolean existsByCodeAndIsDeletedFalse(String code);

    boolean existsByCodeAndIdNotAndIsDeletedFalse(String code, Long id);

    List<Classroom> findByCampusAndIsDeletedFalse(Campus campus);

    List<Classroom> findByStatusAndIsDeletedFalse(ClassroomStatus status);

    List<Classroom> findByRoomTypeAndIsDeletedFalse(RoomType roomType);

    List<Classroom> findByCapacityGreaterThanEqualAndIsDeletedFalse(Integer capacity);

    List<Classroom> findByIsDeletedFalseOrderByCampusAscCodeAsc();

    List<Classroom> findByCampusAndIsDeletedFalseOrderByCodeAsc(Campus campus);
}
