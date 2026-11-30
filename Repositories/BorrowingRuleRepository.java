package Repositories;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;

import Models.BorrowingRule;

public class BorrowingRuleRepository {
    public boolean existsByReaderType(String readerType) throws SQLException {
        String sql = "SELECT 1 FROM borrowing_rules "
                + "WHERE reader_type = ? AND is_active = 1 LIMIT 1";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, readerType);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public Optional<BorrowingRule> findActiveByReaderType(String readerType)
            throws SQLException {
        String sql = "SELECT rule_id, rule_name, reader_type, max_books, loan_days, "
                + "max_renewals, max_renewal_days, "
                + "is_active, updated_by, updated_at "
                + "FROM borrowing_rules WHERE reader_type = ? AND is_active = 1";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, readerType);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }

                Timestamp updatedAt = resultSet.getTimestamp("updated_at");
                BorrowingRule rule = new BorrowingRule(
                        resultSet.getString("rule_id"),
                        resultSet.getString("rule_name"),
                        resultSet.getString("reader_type"),
                        resultSet.getInt("max_books"),
                        resultSet.getInt("loan_days"),
                        resultSet.getBoolean("is_active"),
                        resultSet.getString("updated_by"),
                        updatedAt == null ? null : updatedAt.toLocalDateTime());
                rule.setMaxRenewals(resultSet.getInt("max_renewals"));
                rule.setMaxRenewalDays(resultSet.getInt("max_renewal_days"));
                return Optional.of(rule);
            }
        }
    }
}