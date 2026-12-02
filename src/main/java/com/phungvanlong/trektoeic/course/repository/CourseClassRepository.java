package com.phungvanlong.trektoeic.course.repository;

import com.phungvanlong.trektoeic.course.entity.CourseClass;
import com.phungvanlong.trektoeic.course.enums.ClassStatus;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import java.time.LocalDate;
import java.util.Collection;

/**
 * Spring Data JPA repository for CourseClass with Pessimistic Locking support.
 */
@Repository
public interface CourseClassRepository extends JpaRepository<CourseClass, Long>, JpaSpecificationExecutor<CourseClass> {

    @EntityGraph(attributePaths = {"teacher", "teacher.userProfile", "course"})
    List<CourseClass> findByCourseIdAndIsDeletedFalseOrderByStartDateAsc(Long courseId);

    List<CourseClass> findByCourseIdOrderByStartDateAsc(Long courseId);

    @EntityGraph(attributePaths = {"teacher", "teacher.userProfile", "course"})
    List<CourseClass> findByCourseIdAndStatusAndIsDeletedFalseOrderByStartDateAsc(Long courseId, ClassStatus status);

    @EntityGraph(attributePaths = {"teacher", "teacher.userProfile", "course"})
    Optional<CourseClass> findByIdAndIsDeletedFalse(Long id);

    @EntityGraph(attributePaths = {"teacher", "teacher.userProfile", "course"})
    Optional<CourseClass> findByClassCodeAndIsDeletedFalse(String classCode);

    boolean existsByClassCodeAndIsDeletedFalse(String classCode);

    boolean existsByClassCode(String classCode);

    /**
     * Fetch CourseClass using Pessimistic Write Lock (SELECT ... FOR UPDATE) to prevent
     * concurrent race condition when multiple threads register for the last available seat.
     *
     * @param id CourseClass primary key
     * @return Locked CourseClass instance if found
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({@QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000")})
    @Query("SELECT c FROM CourseClass c WHERE c.id = :id AND c.isDeleted = false")
    Optional<CourseClass> findByIdWithLock(@Param("id") Long id);

    long countByStatusAndIsDeletedFalse(ClassStatus status);

    long countByIsDeletedFalse();

    @Modifying
    @Query("UPDATE CourseClass c SET c.status = :newStatus WHERE c.startDate <= :today AND c.status IN :eligibleStatuses AND c.isDeleted = false")
    int autoTransitionClassesToStatus(@Param("today") LocalDate today,
                                      @Param("eligibleStatuses") Collection<ClassStatus> eligibleStatuses,
                                      @Param("newStatus") ClassStatus newStatus);

    @Modifying
    @Query("UPDATE CourseClass c SET c.status = :closedStatus WHERE c.startDate > :today AND c.startDate <= :lastRegistrationDate AND c.status IN :eligibleStatuses AND c.isDeleted = false")
    int closeRegistrationForUpcomingClasses(@Param("today") LocalDate today,
                                            @Param("lastRegistrationDate") LocalDate lastRegistrationDate,
                                            @Param("eligibleStatuses") Collection<ClassStatus> eligibleStatuses,
                                            @Param("closedStatus") ClassStatus closedStatus);

    @EntityGraph(attributePaths = {"teacher", "teacher.userProfile", "course"})
    List<CourseClass> findByIsDeletedFalseOrderByStartDateAsc();

    /**
     * Batch count active/open classes grouped by course ID in a single query to eliminate N+1 problem.
     */
    @Query("SELECT c.course.id, COUNT(c) FROM CourseClass c WHERE c.course.id IN :courseIds AND c.status = :status AND c.isDeleted = false GROUP BY c.course.id")
    List<Object[]> countOpenClassesByCourseIds(@Param("courseIds") List<Long> courseIds, @Param("status") ClassStatus status);

    @Query("SELECT c.course.id, COUNT(c) FROM CourseClass c WHERE c.course.id IN :courseIds AND c.status = :status AND c.startDate > :today AND c.isDeleted = false GROUP BY c.course.id")
    List<Object[]> countUpcomingOpenClassesByCourseIds(@Param("courseIds") List<Long> courseIds,
                                                        @Param("status") ClassStatus status,
                                                        @Param("today") LocalDate today);

    @EntityGraph(attributePaths = {"teacher", "teacher.userProfile", "course"})
    List<CourseClass> findByCourseIdInAndIsDeletedFalseOrderByStartDateAsc(List<Long> courseIds);

    @EntityGraph(attributePaths = {"teacher", "teacher.userProfile", "course"})
    List<CourseClass> findByTeacherIdAndIsDeletedFalseOrderByStartDateAsc(Long teacherId);

    long countByTeacherIdAndStatusAndIsDeletedFalse(Long teacherId, ClassStatus status);

    long countByTeacherIdAndIsDeletedFalse(Long teacherId);
}
