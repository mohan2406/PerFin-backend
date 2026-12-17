package com.perfin.perfin_api.category;

import com.perfin.perfin_api.category.dto.CategoryGetResponse;
import com.perfin.perfin_api.category.dto.CategoryPostRequest;
import com.perfin.perfin_api.category.dto.TransactionTypeResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public class CategoryRepository {
    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<CategoryGetResponse> categoryGetResponseRowMapper;

    public CategoryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.categoryGetResponseRowMapper = (rs, _) -> new CategoryGetResponse(
                rs.getObject("transaction_category_id", UUID.class),
                rs.getString("category_name"),
                new TransactionTypeResponse(
                        rs.getObject("transaction_type_id", UUID.class),
                        rs.getString("type_name")
                )
        );
    }

    public void createCategory(UUID appUserId, CategoryPostRequest categoryPostRequest) {
        String sql = """
                INSERT INTO transaction_category (app_user_id, transaction_type_id, category_name)
                VALUES (?, ?, ?)
                """;
        jdbcTemplate.update(
                sql,
                appUserId,
                categoryPostRequest.getTransactionTypeId(),
                categoryPostRequest.getCategoryName()
        );
    }

    public boolean isValidTransactionType(UUID transactionTypeId) {
        String sql = "SELECT count(*) AS cnt FROM transaction_type WHERE transaction_type_id = ?";
        Integer cnt = jdbcTemplate.queryForObject(sql, Integer.class, transactionTypeId);
        return cnt != null && cnt > 0;
    }

    public boolean isValidTransactionCategory(UUID transactionTypeId, UUID transactionCategoryId) {
        String sql = """
                SELECT count(*) AS cnt FROM transaction_category
                WHERE transaction_type_id = ? AND transaction_category_id = ?
                """;
        Integer cnt = jdbcTemplate.queryForObject(sql, Integer.class, transactionTypeId, transactionCategoryId);
        return cnt != null && cnt > 0;
    }

    public List<CategoryGetResponse> findAllCategoryByUserId(UUID appUserId) {
        String sql = """
                SELECT c.transaction_category_id, c.category_name, t.transaction_type_id, t.type_name
                FROM transaction_category c JOIN transaction_type t
                USING (transaction_type_id)
                WHERE c.app_user_id = ?
                """;
        return jdbcTemplate.query(sql, categoryGetResponseRowMapper, appUserId);
    }

    public List<CategoryGetResponse> findCategoriesByTypeId(UUID appUserId, UUID typeId) {
        String sql = """
                SELECT c.transaction_category_id, c.category_name, t.transaction_type_id, t.type_name
                FROM transaction_category c JOIN transaction_type t
                USING (transaction_type_id)
                WHERE c.app_user_id = ? AND t.transaction_type_id = ?
                """;
        return jdbcTemplate.query(sql, categoryGetResponseRowMapper, appUserId, typeId);
    }

    public boolean checkUniqueConstraintOnCategory(UUID appUserId, UUID typeId, String categoryName) {
        String sql = """
                SELECT count(*) FROM transaction_category
                WHERE app_user_id = ? and transaction_type_id = ? and category_name = ?
                """;

        Integer cnt = jdbcTemplate.queryForObject(sql, Integer.class, appUserId, typeId, categoryName);
        return cnt == null || cnt == 0;
    }
}
