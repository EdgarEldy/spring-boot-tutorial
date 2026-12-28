package com.edgareldy.springboottutorial.repository;

import com.edgareldy.springboottutorial.entity.token.PasswordResetToken;
import com.edgareldy.springboottutorial.entity.token.PasswordResetTokenType;
import com.edgareldy.springboottutorial.entity.user.AppUser;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

/**
 * Spring Data JPA repository for {@link PasswordResetToken}.
 * <p>
 * Created edgar.muhamyangabo on 10/30/26
 * Author : edgar.muhamyangabo
 * Date : 10/30/26
 * Project : spring-boot-tutorial
 */
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    /**
     * Acquires a pessimistic write lock so two concurrent validateAndConsume
     * calls for the same token cannot both read the row before either has
     * deleted it, which would allow the token to be used twice.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PasswordResetToken> findByToken(String token);

    void deleteAllByExpiryDateBefore(Instant instant);

    /**
     * Loads the pending token of one type for a user, locked so that concurrent
     * wrong guesses are counted one after the other.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PasswordResetToken> findByUserAndType(AppUser user, PasswordResetTokenType type);

    void deleteByUser(AppUser user);

    void deleteByUserAndType(AppUser user, PasswordResetTokenType type);
}
