package com.perfin.perfin_api.validation;

import com.perfin.perfin_api.auth.dto.UserLoginRequest;
import com.perfin.perfin_api.auth.dto.UserRegisterRequest;
import com.perfin.perfin_api.category.dto.CategoryPostRequest;
import com.perfin.perfin_api.transaction.dto.TransactionGetQueryRequest;
import com.perfin.perfin_api.transaction.dto.TransactionPersistRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("DTO Bean Validation")
class DtoValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void initValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Nested
    @DisplayName("UserRegisterRequest")
    class UserRegisterRequestTests {

        @Test
        @DisplayName("should pass when all fields are valid")
        void should_haveNoViolations_when_valid() {
            UserRegisterRequest req = new UserRegisterRequest("Alice", "alice@example.com", "StrongPass123");

            assertThat(validator.validate(req)).isEmpty();
        }

        @Test
        @DisplayName("should fail for blank name, invalid email, and out-of-range password")
        void should_failValidation_when_fieldsInvalid() {
            UserRegisterRequest req = new UserRegisterRequest(" ", "not-an-email", "short");

            Set<ConstraintViolation<UserRegisterRequest>> violations = validator.validate(req);

            assertThat(violations)
                    .extracting(v -> v.getPropertyPath().toString())
                    .containsExactlyInAnyOrder("name", "email", "password");
        }

        @Test
        @DisplayName("should fail when password exceeds 72 characters")
        void should_failValidation_when_passwordTooLong() {
            String over72 = "a".repeat(73);
            UserRegisterRequest req = new UserRegisterRequest("Alice", "alice@example.com", over72);

            assertThat(validator.validate(req))
                    .extracting(v -> v.getPropertyPath().toString())
                    .containsExactly("password");
        }
    }

    @Nested
    @DisplayName("UserLoginRequest")
    class UserLoginRequestTests {

        @Test
        @DisplayName("should pass when email and password are valid")
        void should_haveNoViolations_when_valid() {
            UserLoginRequest req = new UserLoginRequest("alice@example.com", "password123");

            assertThat(validator.validate(req)).isEmpty();
        }

        @Test
        @DisplayName("should fail when email is invalid and password is blank")
        void should_failValidation_when_invalid() {
            UserLoginRequest req = new UserLoginRequest("bad-email", "");

            assertThat(validator.validate(req))
                    .extracting(v -> v.getPropertyPath().toString())
                    .contains("email", "password");
        }
    }

    @Nested
    @DisplayName("CategoryPostRequest")
    class CategoryPostRequestTests {

        @Test
        @DisplayName("should pass when transactionTypeId and categoryName are valid")
        void should_haveNoViolations_when_valid() {
            CategoryPostRequest req = new CategoryPostRequest(UUID.randomUUID(), "Groceries");

            assertThat(validator.validate(req)).isEmpty();
        }

        @Test
        @DisplayName("should fail when typeId is null or categoryName is blank or exceeds 100 chars")
        void should_failValidation_when_invalid() {
            CategoryPostRequest req = new CategoryPostRequest(null, " ".repeat(101));

            assertThat(validator.validate(req))
                    .extracting(v -> v.getPropertyPath().toString())
                    .contains("transactionTypeId", "categoryName");
        }
    }

    @Nested
    @DisplayName("TransactionPersistRequest")
    class TransactionPersistRequestTests {

        @Test
        @DisplayName("should pass when all fields are valid including today's date")
        void should_haveNoViolations_when_valid() {
            TransactionPersistRequest req = new TransactionPersistRequest(
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    new BigDecimal("49.99"),
                    "Weekly groceries",
                    LocalDate.now()
            );

            assertThat(validator.validate(req)).isEmpty();
        }

        @Test
        @DisplayName("should allow null optional description")
        void should_haveNoViolations_when_descriptionIsNull() {
            TransactionPersistRequest req = new TransactionPersistRequest(
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    new BigDecimal("10.00"),
                    null,
                    LocalDate.now().minusDays(1)
            );

            assertThat(validator.validate(req)).isEmpty();
        }

        @Test
        @DisplayName("should fail for non-positive amount, whitespace description, and future date")
        void should_failValidation_when_constraintsViolated() {
            TransactionPersistRequest req = new TransactionPersistRequest(
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    BigDecimal.ZERO,
                    "   ",
                    LocalDate.now().plusDays(1)
            );

            assertThat(validator.validate(req))
                    .extracting(v -> v.getPropertyPath().toString())
                    .containsExactlyInAnyOrder("amount", "description", "transactionDate");
        }
    }

    @Nested
    @DisplayName("TransactionGetQueryRequest")
    class TransactionGetQueryRequestTests {

        @Test
        @DisplayName("should pass when pagination bounds are valid")
        void should_haveNoViolations_when_valid() {
            TransactionGetQueryRequest req = new TransactionGetQueryRequest(
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    1,
                    20
            );

            assertThat(validator.validate(req)).isEmpty();
        }

        @Test
        @DisplayName("should fail when page is below 1 or size exceeds 100")
        void should_failValidation_when_paginationOutOfBounds() {
            TransactionGetQueryRequest req = new TransactionGetQueryRequest(
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty(),
                    0,
                    101
            );

            assertThat(validator.validate(req))
                    .extracting(v -> v.getPropertyPath().toString())
                    .containsExactlyInAnyOrder("page", "size");
        }
    }
}
