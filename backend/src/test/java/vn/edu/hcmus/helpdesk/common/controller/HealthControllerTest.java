package vn.edu.hcmus.helpdesk.common.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import vn.edu.hcmus.helpdesk.identity.infrastructure.JwtAuthenticationFilter;
import vn.edu.hcmus.helpdesk.identity.infrastructure.JwtTokenProvider;
import vn.edu.hcmus.helpdesk.identity.port.UserPrincipalPort;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLTimeoutException;
import java.sql.Statement;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class HealthControllerTest {

    private final DataSource dataSource = mock(DataSource.class);
    private final Connection connection = mock(Connection.class);
    private final Statement statement = mock(Statement.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new HealthController(dataSource))
            .addFilters(new JwtAuthenticationFilter(mock(JwtTokenProvider.class), mock(UserPrincipalPort.class),
                    new ObjectMapper()))
            .build();

    @BeforeEach
    void setUpDatabaseConnection() throws Exception {
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.createStatement()).thenReturn(statement);
    }

    @Test
    void reportsConnectedAfterSuccessfulQuery() throws Exception {
        ResultSet result = mock(ResultSet.class);
        DatabaseMetaData metadata = mock(DatabaseMetaData.class);
        when(statement.executeQuery("SELECT 1")).thenReturn(result);
        when(result.next()).thenReturn(true);
        when(result.getInt(1)).thenReturn(1);
        when(connection.getMetaData()).thenReturn(metadata);
        when(metadata.getDatabaseProductName()).thenReturn("PostgreSQL");
        when(metadata.getDatabaseProductVersion()).thenReturn("17");

        mvc.perform(get("/api/v1/health/db"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("UP"))
                .andExpect(jsonPath("$.data.database").value("CONNECTED"))
                .andExpect(jsonPath("$.data.db_metadata").value("PostgreSQL 17"));

        verify(statement).setQueryTimeout(3);
        verify(result).close();
        verify(statement).close();
        verify(connection).close();
    }

    @Test
    void reportsUnavailableWhenQueryFailsAfterConnecting() throws Exception {
        when(statement.executeQuery("SELECT 1")).thenThrow(new SQLTimeoutException("probe timed out"));

        mvc.perform(get("/api/v1/health/db"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.data.status").value("DOWN"))
                .andExpect(jsonPath("$.data.database").value("DISCONNECTED"))
                .andExpect(jsonPath("$.data.db_metadata").doesNotExist());

        verify(statement).close();
        verify(connection).close();
    }

    @Test
    void renderHealthCheckStillReportsConnectionWithoutRunningProbe() throws Exception {
        DatabaseMetaData metadata = mock(DatabaseMetaData.class);
        when(connection.getMetaData()).thenReturn(metadata);
        when(metadata.getDatabaseProductName()).thenReturn("PostgreSQL");
        when(metadata.getDatabaseProductVersion()).thenReturn("17");

        mvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.database").value("CONNECTED"));

        verify(connection, never()).createStatement();
    }
}
