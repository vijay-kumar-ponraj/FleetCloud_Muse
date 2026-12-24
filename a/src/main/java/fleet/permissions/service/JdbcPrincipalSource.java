package fleet.permissions.service;

import fleet.permissions.domain.Principal;
import fleet.permissions.domain.Role;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.Set;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public class JdbcPrincipalSource implements PrincipalSource {

    private final JdbcClient jdbc;

    public JdbcPrincipalSource(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Principal> find(String userId) {
        return jdbc.sql("SELECT * FROM load_principal(:id)")
                .param("id", userId)
                .query((row, number) -> principal(userId, row))
                .optional();
    }

    private static Principal principal(String userId, ResultSet row) throws SQLException {
        return new Principal(
                userId,
                Role.valueOf(row.getString("role")),
                row.getString("company_id"),
                texts(row.getArray("assigned_company_ids")),
                texts(row.getArray("assigned_store_ids")),
                texts(row.getArray("assigned_store_company_ids")),
                row.getBoolean("active"));
    }

    private static Set<String> texts(Array array) throws SQLException {
        return Set.of((String[]) array.getArray());
    }
}
