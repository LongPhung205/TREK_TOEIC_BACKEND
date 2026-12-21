package com.phungvanlong.trektoeic.account.repository;

import static org.junit.jupiter.api.Assertions.*;
import jakarta.persistence.*;
import jakarta.persistence.Table;
import com.phungvanlong.trektoeic.account.entity.AccountIdentity;
import com.phungvanlong.trektoeic.account.enums.IdentityProvider;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccountIdentityRepositoryTest {
    @Test
    void findsGoogleIdentityByProviderAndSubject() throws Exception {
        Method method = AccountIdentityRepository.class.getMethod(
                "findByProviderAndProviderSubject", IdentityProvider.class, String.class);
        assertTrue(method.getGenericReturnType().getTypeName().contains("Optional"));
        assertTrue(method.getGenericReturnType().getTypeName().contains("AccountIdentity"));
    }

    @Test
    void rejectsDuplicateProviderSubject() throws Exception {
        assertUniqueConstraint("provider", "provider_subject");
    }

    @Test
    void rejectsSecondGoogleIdentityForSameAccount() throws Exception {
        assertUniqueConstraint("account_id", "provider");
        Method method = AccountIdentityRepository.class.getMethod("existsByAccountIdAndProvider", Long.class, IdentityProvider.class);
        assertNotNull(method.getAnnotation(Query.class));
    }

    @Test
    void preventsCaseInsensitiveDuplicateAccountEmails() throws Exception {
        String migration = Files.readString(Path.of("src/main/resources/db/migration/V45__case_insensitive_account_email_uniqueness.sql"));
        assertTrue(migration.toLowerCase().contains("create unique index uk_account_email_lower"));
        assertTrue(migration.toLowerCase().contains("on account (lower(email))"));
    }

    private void assertUniqueConstraint(String... expectedColumns) throws Exception {
        Table table = AccountIdentity.class.getAnnotation(Table.class);
        UniqueConstraint matching = Arrays.stream(table.uniqueConstraints())
                .filter(constraint -> Arrays.equals(constraint.columnNames(), expectedColumns))
                .findFirst().orElse(null);
        assertNotNull(matching, "Expected unique constraint on " + Arrays.toString(expectedColumns));

        String migration = Files.readString(Path.of("src/main/resources/db/migration/V44__add_google_account_identity.sql"));
        assertTrue(migration.contains("UNIQUE (" + String.join(", ", expectedColumns) + ")"));
    }
}
