package edu.nmt.web.utils;

import edu.nmt.web.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Utility class for writing agent log entries to the database.
 */
public class AgentLogWriter {

    /**
     * Writes a log entry to the agent_log table.
     *
     * @param userId        The ID of the user who triggered the agent
     * @param toolName      The name of the tool that was called
     * @param agentInput    The input provided to the agent/tool
     * @param agentOutput   The output/results from the agent/tool
     * @throws SQLException If database operation fails
     */
    public static void logAgentAction(
            int userId,
            String toolName,
            String agentInput,
            String agentOutput)
            throws SQLException {

        Connection connection = null;
        PreparedStatement statement = null;

        try {
            connection = DatabaseConnection.getConnection();

            String sql = """
                    INSERT INTO agent_log (
                        user_id,
                        tool_name,
                        agent_input,
                        agent_output
                    ) VALUES (?, ?, ?, ?)
                    """;

            statement = connection.prepareStatement(sql);
            statement.setInt(1, userId);
            statement.setString(2, toolName);
            statement.setString(3, agentInput);
            statement.setString(4, agentOutput);

            statement.executeUpdate();

        } finally {
            if (statement != null) {
                try {
                    statement.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            if (connection != null) {
                try {
                    connection.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
    }
}
