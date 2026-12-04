package com.sdlcpro.springlens.repository.jdbc;

import com.sdlcpro.springlens.model.jdbc.sql.SqlExecutionInfo;
import com.sdlcpro.springlens.model.jdbc.sql.SqlExecutionSummary;
import com.sdlcpro.springlens.repository.PageableRepository;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link SqlExecutionInfoRepository}.
 *
 * <p>These tests verify the repository interface contract, including its
 * inheritance hierarchy, generic type arguments, and custom query method
 * declaration.
 */
class SqlExecutionInfoRepositoryTest {

    /**
     * Verifies that {@link SqlExecutionInfoRepository} is a non-annotation
     * interface directly extending {@link PageableRepository} with
     * {@link SqlExecutionInfo} and {@link String} type arguments.
     */
    @Test
    void shouldDeclareExpectedInterfaceAndGenericTypes() {
        assertTrue(SqlExecutionInfoRepository.class.isInterface());
        assertFalse(SqlExecutionInfoRepository.class.isAnnotation());

        Type[] genericInterfaces = SqlExecutionInfoRepository.class.getGenericInterfaces();
        assertEquals(1, genericInterfaces.length);

        ParameterizedType pageableRepositoryType = assertInstanceOf(ParameterizedType.class, genericInterfaces[0]);
        assertEquals(PageableRepository.class, pageableRepositoryType.getRawType());

        Type[] actualTypeArguments = pageableRepositoryType.getActualTypeArguments();
        assertAll(
                () -> assertEquals(2, actualTypeArguments.length),
                () -> assertEquals(
                        SqlExecutionInfo.class, actualTypeArguments[0]),
                () -> assertEquals(String.class, actualTypeArguments[1]));
    }

    /**
     * Verifies that {@code getSqlExecutionSummary()} is declared directly with
     * the expected return type, modifiers, parameters, and exception signature.
     */
    @Test
    void shouldDeclareGetSqlExecutionSummaryMethodContract() {
        Method method = getSummaryMethod();

        assertAll(
                () -> assertNotNull(method),
                () -> assertEquals("getSqlExecutionSummary", method.getName()),
                () -> assertEquals(
                        SqlExecutionSummary.class, method.getReturnType()),
                () -> assertEquals(0, method.getParameterCount()),
                () -> assertTrue(Modifier.isPublic(method.getModifiers())),
                () -> assertTrue(Modifier.isAbstract(method.getModifiers())),
                () -> assertFalse(method.isDefault()),
                () -> assertEquals(0, method.getExceptionTypes().length));
    }

    /**
     * Retrieves the custom summary method declared by
     * {@link SqlExecutionInfoRepository}.
     *
     * @return the {@code getSqlExecutionSummary} method
     */
    private Method getSummaryMethod() {
        try {
            return SqlExecutionInfoRepository.class
                    .getDeclaredMethod("getSqlExecutionSummary");
        } catch (NoSuchMethodException exception) {
            throw new AssertionError(
                    "getSqlExecutionSummary method is not declared",
                    exception);
        }
    }
}