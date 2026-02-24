package ru.skillbox.skillfitbox.repository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import ru.skillbox.skillfitbox.entity.AdditionalService;
import ru.skillbox.skillfitbox.entity.Client;
import ru.skillbox.skillfitbox.entity.Locker;
import ru.skillbox.skillfitbox.entity.Trainer;
import ru.skillbox.skillfitbox.entity.TrainerStatus;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Repository
@Slf4j
@RequiredArgsConstructor
public class ClientRepository {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Client> clientRowMapper = (rs, rowNum) -> {
        Client client = new Client();

        client.setId(rs.getObject("id", UUID.class));
        client.setSurname(rs.getString("surname"));
        client.setName(rs.getString("name"));
        client.setPatronymic(rs.getString("patronymic"));

        Date birthday = rs.getDate("birthday");
        client.setBirthday(birthday != null ? birthday.toLocalDate() : null);

        client.setPhone(rs.getString("phone"));
        client.setEmail(rs.getString("email"));
        client.setIsActive(rs.getBoolean("is_active"));

        Timestamp created = rs.getTimestamp("created_datetime");
        Timestamp updated = rs.getTimestamp("updated_datetime");
        client.setCreatedDatetime(created != null ? created.toLocalDateTime() : null);
        client.setUpdatedDatetime(updated != null ? updated.toLocalDateTime() : null);

        return client;
    };

    public Client save(Client client) {
        String sql = """
                INSERT INTO clients (
                    id, surname, name, patronymic, birthday, phone, email,
                    is_active, locker_id, trainer_id, created_datetime, updated_datetime
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        UUID id = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        UUID lockerId = client.getLocker() != null ? client.getLocker().getId() : null;
        UUID trainerId = client.getTrainer() != null ? client.getTrainer().getId() : null;

        log.debug("Save client id={}", id);

        jdbcTemplate.update(sql,
                id,
                client.getSurname(),
                client.getName(),
                client.getPatronymic(),
                client.getBirthday(),
                client.getPhone(),
                client.getEmail(),
                client.getIsActive(),
                lockerId,
                trainerId,
                now,
                now
        );

        client.setId(id);
        client.setCreatedDatetime(now);
        client.setUpdatedDatetime(now);
        return client;
    }

    public Client update(Client client) {
        String sql = """
                UPDATE clients
                SET surname = ?,
                    name = ?,
                    patronymic = ?,
                    birthday = ?,
                    phone = ?,
                    email = ?,
                    is_active = ?,
                    locker_id = ?,
                    trainer_id = ?,
                    updated_datetime = ?
                WHERE id = ?
                """;

        LocalDateTime now = LocalDateTime.now();

        UUID lockerId = client.getLocker() != null ? client.getLocker().getId() : null;
        UUID trainerId = client.getTrainer() != null ? client.getTrainer().getId() : null;

        log.debug("Update client id={}", client.getId());

        jdbcTemplate.update(sql,
                client.getSurname(),
                client.getName(),
                client.getPatronymic(),
                client.getBirthday(),
                client.getPhone(),
                client.getEmail(),
                client.getIsActive(),
                lockerId,
                trainerId,
                now,
                client.getId()
        );

        client.setUpdatedDatetime(now);
        return client;
    }

    public Client findById(UUID id) {
        String sql = """
                SELECT id, surname, name, patronymic, birthday, phone, email, is_active, created_datetime, updated_datetime
                FROM clients
                WHERE id = ?
                """;

        log.debug("Find client by id={}", id);

        List<Client> list = jdbcTemplate.query(sql, clientRowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<Client> findAll() {
        String sql = """
                SELECT id, surname, name, patronymic, birthday, phone, email, is_active, created_datetime, updated_datetime
                FROM clients
                ORDER BY created_datetime DESC
                """;

        log.debug("Find all clients");
        return jdbcTemplate.query(sql, clientRowMapper);
    }

    public List<String> findClientNamesByTrainerId(UUID trainerId) {
        String sql = """
                SELECT surname || ' ' || name || COALESCE(' ' || patronymic, '') AS client_name
                FROM clients
                WHERE trainer_id = ?
                ORDER BY surname, name
                """;

        log.debug("Find client names by trainerId={}", trainerId);

        return jdbcTemplate.query(sql, (rs, rowNum) -> rs.getString("client_name"), trainerId);
    }

    public Client findClientDetailById(UUID id) {
        String sql = """
            SELECT
                c.*,

                t.id as trainer_id,
                t.surname as trainer_surname,
                t.name as trainer_name,
                t.patronymic as trainer_patronymic,
                t.phone as trainer_phone,
                t.status as trainer_status,
                t.created_datetime as trainer_created_datetime,
                t.updated_datetime as trainer_updated_datetime,

                l.id as locker_id,
                l.number as locker_number,
                l.created_datetime as locker_created_datetime,
                l.updated_datetime as locker_updated_datetime,

                s.id as service_id,
                s.name as service_name,
                s.created_datetime as service_created_datetime,
                s.updated_datetime as service_updated_datetime
            FROM clients c
            LEFT JOIN trainers t ON c.trainer_id = t.id
            LEFT JOIN lockers l ON c.locker_id = l.id
            LEFT JOIN client_services cs ON c.id = cs.client_id
            LEFT JOIN services s ON cs.service_id = s.id
            WHERE c.id = ?
            ORDER BY s.name
            """;

        log.debug("Find client detail by id={}", id);

        return jdbcTemplate.query(sql, rs -> {
            Client client = null;
            List<AdditionalService> services = new ArrayList<>();

            while (rs.next()) {
                if (client == null) {
                    client = clientRowMapper.mapRow(rs, 0);

                    UUID trainerId = rs.getObject("trainer_id", UUID.class);
                    if (trainerId != null) {
                        client.setTrainer(mapTrainer(rs));
                    }

                    UUID lockerId = rs.getObject("locker_id", UUID.class);
                    if (lockerId != null) {
                        client.setLocker(mapLocker(rs));
                    }
                }

                String serviceId = rs.getString("service_id");
                if (serviceId != null) {
                    AdditionalService s = new AdditionalService();
                    s.setId(serviceId);
                    s.setName(rs.getString("service_name"));

                    Timestamp sCreated = rs.getTimestamp("service_created_datetime");
                    Timestamp sUpdated = rs.getTimestamp("service_updated_datetime");
                    s.setCreatedDatetime(sCreated != null ? sCreated.toLocalDateTime() : null);
                    s.setUpdatedDatetime(sUpdated != null ? sUpdated.toLocalDateTime() : null);

                    services.add(s);
                }
            }

            if (client != null) {
                client.setServices(services);
            }

            return client; // может быть null, если клиента нет
        }, id);
    }
    private Trainer mapTrainer(java.sql.ResultSet rs) throws java.sql.SQLException {
        Trainer trainer = new Trainer();
        trainer.setId(rs.getObject("trainer_id", UUID.class));
        trainer.setSurname(rs.getString("trainer_surname"));
        trainer.setName(rs.getString("trainer_name"));
        trainer.setPatronymic(rs.getString("trainer_patronymic"));
        trainer.setPhone(rs.getString("trainer_phone"));
        trainer.setStatus(TrainerStatus.valueOf(rs.getString("trainer_status")));

        Timestamp created = rs.getTimestamp("trainer_created_datetime");
        Timestamp updated = rs.getTimestamp("trainer_updated_datetime");
        trainer.setCreatedDatetime(created != null ? created.toLocalDateTime() : null);
        trainer.setUpdatedDatetime(updated != null ? updated.toLocalDateTime() : null);

        return trainer;
    }

    private Locker mapLocker(java.sql.ResultSet rs) throws java.sql.SQLException {
        Locker locker = new Locker();
        locker.setId(rs.getObject("locker_id", UUID.class));
        locker.setNumber(rs.getInt("locker_number"));

        Timestamp created = rs.getTimestamp("locker_created_datetime");
        Timestamp updated = rs.getTimestamp("locker_updated_datetime");
        locker.setCreatedDatetime(created != null ? created.toLocalDateTime() : null);
        locker.setUpdatedDatetime(updated != null ? updated.toLocalDateTime() : null);

        return locker;
    }
}