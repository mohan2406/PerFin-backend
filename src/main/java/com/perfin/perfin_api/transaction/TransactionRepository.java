package com.perfin.perfin_api.transaction;

import com.perfin.perfin_api.category.dto.CategoryGetResponse;
import com.perfin.perfin_api.category.dto.TransactionTypeResponse;
import com.perfin.perfin_api.transaction.dto.*;
import org.springframework.dao.support.DataAccessUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
public class TransactionRepository {
    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;
    private final RowMapper<TransactionGetResponse> transactionGetResponseRowMapper;
    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "transactionDate", "t.date",
            "amount", "t.amount"
    );

    public TransactionRepository(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.namedParameterJdbcTemplate = namedParameterJdbcTemplate;
        this.transactionGetResponseRowMapper = (rs, _) -> new TransactionGetResponse(
                rs.getObject("transaction_id", UUID.class),
                rs.getBigDecimal("amount"),
                rs.getString("description"),
                rs.getObject("date", LocalDate.class),
                new CategoryGetResponse(
                        rs.getObject("transaction_category_id", UUID.class),
                        rs.getString("category_name"),
                        new TransactionTypeResponse(
                                rs.getObject("transaction_type_id", UUID.class),
                                rs.getString("type_name")
                        )
                )
        );
    }

    public void createTransaction(UUID appUserId, TransactionPersistRequest transactionPersistRequest) {
        String sql = """
                INSERT INTO transaction (
                app_user_id,
                transaction_category_id,
                amount,
                description,
                date
                ) VALUES(?, ?, ?, ?, ?)
                """;
        jdbcTemplate.update(
                sql,
                appUserId,
                transactionPersistRequest.getCategoryId(),
                transactionPersistRequest.getAmount(),
                transactionPersistRequest.getDescription(),
                transactionPersistRequest.getTransactionDate()
        );
    }

    public int updateTransaction(
            UUID appUserId,
            UUID transactionId,
            TransactionPersistRequest transactionPersistRequest
    ) {
        String sql = """
                UPDATE transaction
                SET transaction_category_id = ?,
                    amount = ?,
                    description = ?,
                    date = ?
                WHERE transaction_id = ? AND app_user_id = ?
                """;
        return jdbcTemplate.update(
                sql,
                transactionPersistRequest.getCategoryId(),
                transactionPersistRequest.getAmount(),
                transactionPersistRequest.getDescription(),
                transactionPersistRequest.getTransactionDate(),
                transactionId,
                appUserId
        );
    }

    public int deleteTransaction(UUID appUserId, UUID transactionId) {
        String sql = """
                DELETE FROM transaction
                WHERE transaction_id = ? AND app_user_id = ?
                """;
        return jdbcTemplate.update(sql, transactionId, appUserId);
    }

    public Optional<TransactionGetResponse> findTransactionById(UUID appUserId, UUID transactionID) {
        String sql = """
                SELECT t.transaction_id, t.amount,
                t.description, t.date,
                c.transaction_category_id, c.category_name,
                ty.transaction_type_id, ty.type_name
                FROM transaction t
                JOIN transaction_category c
                USING (transaction_category_id)
                JOIN transaction_type ty
                USING (transaction_type_id)
                WHERE t.app_user_id = ? AND t.transaction_id = ?
                """;

        List<TransactionGetResponse> t = jdbcTemplate.query(sql, transactionGetResponseRowMapper, appUserId, transactionID);
        return Optional.ofNullable(DataAccessUtils.singleResult(t));
    }

    private void appendFiltersForGetAll(StringBuilder sql, MapSqlParameterSource params, TransactionGetQueryRequest transactionGetQueryRequest) {
        if (transactionGetQueryRequest.from().isPresent()) {
            sql.append(" AND t.date >= :from");
            params.addValue("from", transactionGetQueryRequest.from().get());
        }

        if (transactionGetQueryRequest.to().isPresent()) {
            sql.append(" AND t.date < :to");
            params.addValue("to", transactionGetQueryRequest.to().get());
        }

        if (transactionGetQueryRequest.categoryId().isPresent()) {
            sql.append(" AND c.transaction_category_id = :categoryId");
            params.addValue("categoryId", transactionGetQueryRequest.categoryId().get());
        }

        if (transactionGetQueryRequest.typeId().isPresent()) {
            sql.append(" AND ty.transaction_type_id = :typeId");
            params.addValue("typeId", transactionGetQueryRequest.typeId().get());
        }
    }

    public List<TransactionGetResponse> findAllTransaction(
            UUID appUserId,
            TransactionGetQueryRequest transactionGetQueryRequest
    ) {
        StringBuilder sql = new StringBuilder("""
                SELECT t.transaction_id, t.amount,
                t.description, t.date,
                c.transaction_category_id, c.category_name,
                ty.transaction_type_id, ty.type_name
                FROM transaction t
                JOIN transaction_category c
                USING (transaction_category_id)
                JOIN transaction_type ty
                USING (transaction_type_id)
                WHERE t.app_user_id = :userId
                """);

        MapSqlParameterSource params = new MapSqlParameterSource().addValue("userId", appUserId);

        // appends filters
        appendFiltersForGetAll(sql, params, transactionGetQueryRequest);

        // Only adds ORDER BY clause if sortBy query param is present
        if (transactionGetQueryRequest.sortBy().isPresent()) {
            String sortColumn = SORT_COLUMNS.getOrDefault(
                    transactionGetQueryRequest.sortBy().get(),
                    "t.date"
            );
            sql.append(String.format(" ORDER BY %s", sortColumn));

            if (transactionGetQueryRequest.direction().isPresent()) {
                String dir = "ASC".equalsIgnoreCase(transactionGetQueryRequest.direction().get()) ? "ASC" : "DESC";
                sql.append(String.format(" %s", dir));
            }
            sql.append(", t.transaction_id DESC");
        }

        // Pagination
        Integer size = transactionGetQueryRequest.size();
        Long offset = (long) (transactionGetQueryRequest.page() - 1) * size;
        sql.append(" LIMIT :limit OFFSET :offset");
        params.addValue("limit", size);
        params.addValue("offset", offset);

        return namedParameterJdbcTemplate.query(
                sql.toString(),
                params,
                transactionGetResponseRowMapper
        );
    }

    public Long countAllTransactionOfUser(
            UUID appUserId,
            TransactionGetQueryRequest transactionGetQueryRequest
    ) {
        StringBuilder sql = new StringBuilder("""
                SELECT COUNT(*)
                FROM transaction t
                JOIN transaction_category c
                USING (transaction_category_id)
                JOIN transaction_type ty
                USING (transaction_type_id)
                WHERE t.app_user_id = :userId
                """);

        MapSqlParameterSource params = new MapSqlParameterSource().addValue("userId", appUserId);

        // appends filters
        appendFiltersForGetAll(sql, params, transactionGetQueryRequest);

        //noinspection SqlSourceToSinkFlow
        Long cnt = namedParameterJdbcTemplate.queryForObject(
                sql.toString(),
                params,
                Long.class
        );

        return cnt != null ? cnt : 0L;
    }

    private void appendFiltersForTransactionSummary(
            StringBuilder sql,
            MapSqlParameterSource params,
            TransactionSummaryQueryRequest transactionSummaryQueryRequest
    ) {
        if (transactionSummaryQueryRequest.from().isPresent()) {
            sql.append(" AND t.date >= :from");
            params.addValue("from", transactionSummaryQueryRequest.from().get());
        }

        if (transactionSummaryQueryRequest.to().isPresent()) {
            sql.append(" AND t.date < :to");
            params.addValue("to", transactionSummaryQueryRequest.to().get());
        }
    }

    public Optional<IncomeExpenseDto> calculateIncomeExpense(
            UUID appUserId,
            TransactionSummaryQueryRequest transactionSummaryQueryRequest
    ) {
        StringBuilder sql = new StringBuilder("""
                SELECT
                COALESCE(SUM(t.amount) FILTER (WHERE ty.type_name = 'INCOME'), 0) AS income,
                COALESCE(SUM(t.amount) FILTER (WHERE ty.type_name = 'EXPENSE'), 0) AS expense
                FROM transaction t
                JOIN transaction_category c
                USING (transaction_category_id)
                JOIN transaction_type ty
                USING (transaction_type_id)
                WHERE t.app_user_id = :userId
                """);

        MapSqlParameterSource params = new MapSqlParameterSource().addValue("userId", appUserId);

        appendFiltersForTransactionSummary(sql, params, transactionSummaryQueryRequest);

        //noinspection SqlSourceToSinkFlow
        return Optional.ofNullable(namedParameterJdbcTemplate.queryForObject(
                sql.toString(),
                params,
                (rs, _) -> new IncomeExpenseDto(
                        rs.getBigDecimal("income"),
                        rs.getBigDecimal("expense")
                )
        ));
    }

    public List<ExpenseCategorySummary> calculateExpenseBreakdownByCategory(
            UUID appUserId,
            TransactionSummaryQueryRequest transactionSummaryQueryRequest
    ) {
        StringBuilder sql = new StringBuilder("""
                SELECT
                c.transaction_category_id AS transaction_category_id,
                c.category_name AS category_name,
                SUM(t.amount) AS expense,
                ROUND(SUM(t.amount) * 100.0 / SUM(SUM(t.amount)) OVER(), 2) AS percentage
                FROM transaction t
                JOIN transaction_category c
                USING (transaction_category_id)
                JOIN transaction_type ty
                USING (transaction_type_id)
                WHERE t.app_user_id = :userId
                AND ty.type_name = 'EXPENSE'
                GROUP BY c.category_name, c.transaction_category_id
                ORDER BY percentage DESC
                """);

        MapSqlParameterSource params = new MapSqlParameterSource().addValue("userId", appUserId);

        appendFiltersForTransactionSummary(sql, params, transactionSummaryQueryRequest);

        //noinspection SqlSourceToSinkFlow
        return namedParameterJdbcTemplate.query(
                sql.toString(),
                params,
                (rs, _) -> new ExpenseCategorySummary(
                        rs.getObject("transaction_category_id", UUID.class),
                        rs.getString("category_name"),
                        rs.getBigDecimal("expense"),
                        rs.getBigDecimal("percentage")
                )
        );
    }

}
