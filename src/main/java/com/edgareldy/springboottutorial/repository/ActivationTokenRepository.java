package com.edgareldy.springboottutorial.repository;

import com.edgareldy.springboottutorial.entity.token.ActivationToken;
import com.edgareldy.springboottutorial.entity.user.AppUser;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

/**
 * Spring Data JPA repository for {@link ActivationToken}.
 * <p>
 * Created edgar.muhamyangabo on 10/30/26
 * Author : edgar.muhamyangabo
 * Date : 10/30/26
 * Project : spring-boot-tutorial
 */
public interface ActivationTokenRepository extends JpaRepository<ActivationToken, Long> {

    /**
     * Acquires a pessimistic write lock so two concurrent validate calls for
     * the same token cannot both read {@code validatedAt == null} before
     * either sets it.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ActivationToken> findByToken(String token);

    /**
     * Looks up an activation token by both owner and token value. Used by the
     * OTP flow to scope the lookup to a specific user, preventing two users
     * who happen to share the same 6-digit OTP from activating each other's
     * account.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ActivationToken> findByUserAndToken(AppUser user, String token);

    void deleteAllByExpiresAtBefore(Instant instant);

    /**
     * Loads the single pending code of a user, locked so that concurrent wrong
     * guesses are counted one after the other.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ActivationToken> findByUser(AppUser user);

    void deleteByUser(AppUser user);
}
