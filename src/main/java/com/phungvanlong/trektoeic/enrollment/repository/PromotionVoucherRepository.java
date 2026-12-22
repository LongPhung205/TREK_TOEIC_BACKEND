package com.phungvanlong.trektoeic.enrollment.repository;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;

import com.phungvanlong.trektoeic.enrollment.entity.PromotionVoucher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for PromotionVoucher with Pessimistic Locking support.
 */
@Repository
public interface PromotionVoucherRepository extends JpaRepository<PromotionVoucher, Long> {

    Optional<PromotionVoucher> findByVoucherCodeAndIsDeletedFalse(String voucherCode);

    boolean existsByVoucherCodeAndIsDeletedFalse(String voucherCode);

    Optional<PromotionVoucher> findByIdAndIsDeletedFalse(Long id);

    List<PromotionVoucher> findAllByIsDeletedFalseOrderByCreatedAtDesc();

    /**
     * Fetch PromotionVoucher using Pessimistic Write Lock (SELECT ... FOR UPDATE)
     * to safely increment usedCount without concurrency race conditions.
     *
     * @param voucherCode Voucher promotional code
     * @return Locked PromotionVoucher instance if found
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints({@QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000")})
    @Query("SELECT v FROM PromotionVoucher v WHERE v.voucherCode = :voucherCode AND v.isDeleted = false")
    Optional<PromotionVoucher> findByVoucherCodeWithLock(@Param("voucherCode") String voucherCode);

    long countByIsDeletedFalse();

    @Query("SELECT COALESCE(SUM(v.usedCount), 0) FROM PromotionVoucher v WHERE v.isDeleted = false")
    Long sumUsedCount();
}
