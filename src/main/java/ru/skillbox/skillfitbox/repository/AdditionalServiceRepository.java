package ru.skillbox.skillfitbox.repository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import ru.skillbox.skillfitbox.entity.AdditionalService;

import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;

@Slf4j
@Repository
@RequiredArgsConstructor
public class AdditionalServiceRepository {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<AdditionalService> serviceRowMapper = (rs, rowNum) -> {
        AdditionalService s = new AdditionalService();
        s.setId(rs.getString("id"));
        s.setName(rs.getString("name"));

        s.setPrice(rs.getInt("price"));

        Timestamp created = rs.getTimestamp("created_datetime");
        Timestamp updated = rs.getTimestamp("updated_datetime");
        s.setCreatedDatetime(created != null ? created.toLocalDateTime() : null);
        s.setUpdatedDatetime(updated != null ? updated.toLocalDateTime() : null);

        return s;
    };

    public AdditionalService findById(String id) {
        String sql = "SELECT id, name, price, created_datetime, updated_datetime FROM services WHERE id = ?";
        log.debug("Find service by id={}", id);

        List<AdditionalService> list = jdbcTemplate.query(sql, serviceRowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<AdditionalService> findAll() {
        String sql = "SELECT id, name, price, created_datetime, updated_datetime FROM services ORDER BY name";
        log.debug("Find all services");

        return jdbcTemplate.query(sql, serviceRowMapper);
    }

    public void addServiceToClient(UUID clientId, String serviceId) {
        String sql = """
                INSERT INTO client_services (client_id, service_id)
                VALUES (?, ?)
                ON CONFLICT (client_id, service_id) DO NOTHING
                """;
        log.debug("Add service to client clientId={}, serviceId={}", clientId, serviceId);

        jdbcTemplate.update(sql, clientId, serviceId);
    }

    public List<String> findClientNamesByServiceId(String serviceId) {
        String sql = """
                SELECT c.surname || ' ' || c.name || COALESCE(' ' || c.patronymic, '') AS client_name
                FROM clients c
                INNER JOIN client_services cs ON c.id = cs.client_id
                WHERE cs.service_id = ?
                ORDER BY client_name
                """;
        log.debug("Find client names by serviceId={}", serviceId);

        return jdbcTemplate.query(sql, (rs, rowNum) -> rs.getString("client_name"), serviceId);
    }
}