package com.smartdesk.repository;

import com.smartdesk.entity.RefreshToken;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
  Optional<RefreshToken> findByTokenHashAndRevokedFalse(String hash);

  // Returns 1 only for the first request that uses the token; the database makes any other request
  // wait and then see 0.
  @Modifying
  @Query("update RefreshToken r set r.revoked=true where r.id=:id and r.revoked=false")
  int useOnce(Long id);

  @Modifying
  @Query("update RefreshToken r set r.revoked=true where r.user.id=:userId and r.revoked=false")
  void revokeAll(Long userId);
}
