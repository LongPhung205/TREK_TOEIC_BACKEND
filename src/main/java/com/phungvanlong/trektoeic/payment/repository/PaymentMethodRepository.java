package com.phungvanlong.trektoeic.payment.repository;

import com.phungvanlong.trektoeic.payment.entity.PaymentMethod;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentMethodRepository extends JpaRepository<PaymentMethod, Integer> {

    Optional<PaymentMethod> findByMethodCode(String methodCode);

    List<PaymentMethod> findByIsActiveTrue();
}
