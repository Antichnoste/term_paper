package ru.itmo.pathologic.repository;

import java.time.Instant;
import java.sql.Timestamp;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.itmo.pathologic.config.security.UserPrincipal;

@Repository
@RequiredArgsConstructor
public class RememberedLoginRepository {
    private final JdbcTemplate jdbc;

    public void save(byte[] hash, UserPrincipal user, Instant expiresAt) {
        jdbc.update("DELETE FROM pathologic_remembered_login WHERE expires_at <= now()");
        jdbc.update("""
                INSERT INTO pathologic_remembered_login (token_hash, user_id, role_version, expires_at)
                VALUES (?, ?, ?, ?)
                """, hash, user.id(), user.roleVersion(), Timestamp.from(expiresAt));
    }

    public Optional<UserPrincipal> find(byte[] hash) {
        return jdbc.query("""
                SELECT user_id, login, role, role_version
                FROM pathologic_remembered_login JOIN pathologic_app_user USING (user_id, role_version)
                WHERE token_hash = ? AND expires_at > now()
                """, (r, n) -> new UserPrincipal(r.getInt(1), r.getString(2), r.getString(3), r.getInt(4), null),
                hash).stream().findFirst();
    }

    public void revoke(byte[] hash) {
        jdbc.update("DELETE FROM pathologic_remembered_login WHERE token_hash = ?", hash);
    }

    public void revokeAll(int id) {
        jdbc.update("DELETE FROM pathologic_remembered_login WHERE user_id = ?", id);
    }
}
