package com.relief.donation;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class DonationSchemaFixTest {
    @Test
    void dropsTheOldStatusRuleOnStartup() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        new DonationSchemaFix(jdbc).run(null);
        verify(jdbc).execute(DonationSchemaFix.SQL);
    }

    @Test
    void aFailureNeverStopsTheApp() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        doThrow(new DataAccessResourceFailureException("no table")).when(jdbc).execute(anyString());
        assertDoesNotThrow(() -> new DonationSchemaFix(jdbc).run(null));
    }
}
