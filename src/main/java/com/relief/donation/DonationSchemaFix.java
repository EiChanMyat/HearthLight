package com.relief.donation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Older databases (for example the one on Neon) were created when a donation could only be OFFERED, RECEIVED or NOT_RECEIVED.
 * Hibernate may have written that list into the table as a check rule, and "update" never changes an existing rule, so the new
 * statuses CONFIRMED and REJECTED would be refused. This drops that old rule when the app starts. It does nothing if the rule is
 * not there, and a failure here never stops the app from starting.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DonationSchemaFix implements ApplicationRunner {
    static final String SQL = "ALTER TABLE donations DROP CONSTRAINT IF EXISTS donations_status_check";

    private final JdbcTemplate jdbc;

    @Override
    public void run(ApplicationArguments args) {
        try {
            jdbc.execute(SQL);
        } catch (DataAccessException e) {
            log.warn("Could not drop the old donation status rule (fine if there is none): {}", e.getMostSpecificCause().getMessage());
        }
    }
}
