package ru.skillbox.skillfitbox.repository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import ru.skillbox.skillfitbox.entity.Client;
import ru.skillbox.skillfitbox.entity.Locker;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
@Slf4j
public class LockerRepository {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Locker> lockerWithClientRowMapper = (rs, rowNum) -> {
        Locker locker = new Locker();
        locker.setId(rs.getObject("l_id", UUID.class));
        locker.setNumber(rs.getInt("l_number"));

        Timestamp lCreated = rs.getTimestamp("l_created_datetime");
        Timestamp lUpdated = rs.getTimestamp("l_updated_datetime");
        locker.setCreatedDatetime(lCreated != null ? lCreated.toLocalDateTime() : null);
        locker.setUpdatedDatetime(lUpdated != null ? lUpdated.toLocalDateTime() : null);

        UUID clientId = rs.getObject("id", UUID.class);
        if (clientId != null) {
            Client client = new Client();
            client.setId(clientId);
            client.setSurname(rs.getString("surname"));
            client.setName(rs.getString("name"));
            client.setPatronymic(rs.getString("patronymic"));

            Date birthday = rs.getDate("birthday");
            client.setBirthday(birthday != null ? birthday.toLocalDate() : null);

            client.setPhone(rs.getString("phone"));
            client.setEmail(rs.getString("email"));
            client.setIsActive(rs.getBoolean("is_active"));

            Timestamp cCreated = rs.getTimestamp("created_datetime");
            Timestamp cUpdated = rs.getTimestamp("updated_datetime");
            client.setCreatedDatetime(cCreated != null ? cCreated.toLocalDateTime() : null);
            client.setUpdatedDatetime(cUpdated != null ? cUpdated.toLocalDateTime() : null);

            locker.setClient(client);
        }

        return locker;
    };

    public Locker findById(UUID id) {
        String sql = """
                SELECT c.*,
                       l.id as l_id,
                       l.number as l_number,
                       l.created_datetime as l_created_datetime,
                       l.updated_datetime as l_updated_datetime
                FROM lockers l
                LEFT JOIN clients c ON l.client_id = c.id
                WHERE l.id = ?
                """;

        log.debug("Find locker by id={}", id);

        List<Locker> list = jdbcTemplate.query(sql, lockerWithClientRowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<Locker> findAllWithClientInfo() {
        String sql = """
                SELECT c.*,
                       l.id as l_id,
                       l.number as l_number,
                       l.created_datetime as l_created_datetime,
                       l.updated_datetime as l_updated_datetime
                FROM lockers l
                LEFT JOIN clients c ON l.client_id = c.id
                ORDER BY l.number
                """;

        log.debug("Find all lockers with client info");
        return jdbcTemplate.query(sql, lockerWithClientRowMapper);
    }

    public void update(Locker locker) {
        String sql = "UPDATE lockers SET client_id = ?, updated_datetime = ? WHERE id = ?";

        UUID clientId = locker.getClient() != null ? locker.getClient().getId() : null;
        LocalDateTime now = LocalDateTime.now();

        log.debug("Update locker id={}, set clientId={}", locker.getId(), clientId);

        jdbcTemplate.update(sql, clientId, now, locker.getId());

        locker.setUpdatedDatetime(now);
    }
}