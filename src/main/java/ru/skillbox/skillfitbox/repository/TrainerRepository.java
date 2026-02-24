package ru.skillbox.skillfitbox.repository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import ru.skillbox.skillfitbox.entity.Trainer;
import ru.skillbox.skillfitbox.entity.TrainerStatus;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Repository
@RequiredArgsConstructor
public class TrainerRepository {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Trainer> trainerRowMapper = (rs, rowNum) -> {
        Trainer t = new Trainer();
        t.setId((UUID) rs.getObject("id"));
        t.setSurname(rs.getString("surname"));
        t.setName(rs.getString("name"));
        t.setPatronymic(rs.getString("patronymic"));
        t.setPhone(rs.getString("phone"));
        t.setStatus(TrainerStatus.valueOf(rs.getString("status")));

        Timestamp created = rs.getTimestamp("created_datetime");
        Timestamp updated = rs.getTimestamp("updated_datetime");
        t.setCreatedDatetime(created != null ? created.toLocalDateTime() : null);
        t.setUpdatedDatetime(updated != null ? updated.toLocalDateTime() : null);

        return t;
    };

    public Trainer save(Trainer trainer) {
        String sql = """
                INSERT INTO trainers (id, surname, name, patronymic, phone, status, created_datetime, updated_datetime)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        UUID id = trainer.getId() != null ? trainer.getId() : UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        log.debug("Save trainer id={}", id);

        jdbcTemplate.update(sql,
                id,
                trainer.getSurname(),
                trainer.getName(),
                trainer.getPatronymic(),
                trainer.getPhone(),
                trainer.getStatus().name(),
                now,
                now
        );

        trainer.setId(id);
        trainer.setCreatedDatetime(now);
        trainer.setUpdatedDatetime(now);
        return trainer;
    }

    public Trainer update(Trainer trainer) {
        String sql = """
                UPDATE trainers
                SET surname = ?, name = ?, patronymic = ?, phone = ?, status = ?, updated_datetime = ?
                WHERE id = ?
                """;

        LocalDateTime now = LocalDateTime.now();

        log.debug("Update trainer id={}", trainer.getId());

        jdbcTemplate.update(sql,
                trainer.getSurname(),
                trainer.getName(),
                trainer.getPatronymic(),
                trainer.getPhone(),
                trainer.getStatus().name(),
                now,
                trainer.getId()
        );

        trainer.setUpdatedDatetime(now);
        return trainer;
    }

    public Trainer findById(UUID id) {
        String sql = "SELECT id, surname, name, patronymic, phone, status, created_datetime, updated_datetime FROM trainers WHERE id = ?";
        log.debug("Find trainer by id={}", id);

        List<Trainer> list = jdbcTemplate.query(sql, trainerRowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<Trainer> findAll() {
        String sql = "SELECT id, surname, name, patronymic, phone, status, created_datetime, updated_datetime FROM trainers ORDER BY created_datetime DESC";
        log.debug("Find all trainers");

        return jdbcTemplate.query(sql, trainerRowMapper);
    }
}