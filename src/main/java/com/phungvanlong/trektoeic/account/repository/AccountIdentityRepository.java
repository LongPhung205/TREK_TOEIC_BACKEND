package com.phungvanlong.trektoeic.account.repository;

import com.phungvanlong.trektoeic.account.entity.AccountIdentity;
import com.phungvanlong.trektoeic.account.enums.IdentityProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AccountIdentityRepository extends JpaRepository<AccountIdentity, Long> {
    Optional<AccountIdentity> findByProviderAndProviderSubject(IdentityProvider provider, String providerSubject);

    @Query("select (count(identity) > 0) from AccountIdentity identity where identity.account.id = :accountId and identity.provider = :provider")
    boolean existsByAccountIdAndProvider(@Param("accountId") Long accountId,
                                         @Param("provider") IdentityProvider provider);
}
