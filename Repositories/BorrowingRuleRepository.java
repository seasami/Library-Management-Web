package Repositories;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;

import Models.BorrowingRule;

public class BorrowingRuleRepository {
    public Optional<BorrowingRule> findActiveByReaderType(String readerType)
            throws SQLException {
        String sql = "SELECT rule_id, rule_name, reader_type, max_books, loan_days, "
                + "min_age_for_restricted_books, is_active, updated_by, updated_at "
                + "FROM borrowing_rules WHERE reader_type = ? AND is_active = 1";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, readerType);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }

                BorrowingRule rule = new BorrowingRule();
                rule.setRuleId(resultSet.getString("rule_id"));
                rule.setRuleName(resultSet.getString("rule_name"));
                rule.setReaderType(resultSet.getString("reader_type"));
                rule.setMaxBooks(resultSet.getInt("max_books"));
                rule.setLoanDays(resultSet.getInt("loan_days"));
                rule.setMinAgeForRestrictedBooks(
                        resultSet.getInt("min_age_for_restricted_books"));
                rule.setIsActive(resultSet.getBoolean("is_active"));
                rule.setUpdatedBy(resultSet.getString("updated_by"));
                Timestamp updatedAt = resultSet.getTimestamp("updated_at");
                if (updatedAt != null) {
                    rule.setUpdatedAt(updatedAt.toLocalDateTime());
                }
                return Optional.of(rule);
            }
        }
    }
}
