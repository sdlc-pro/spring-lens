package com.sdlcpro.springlens.insight.jdbc.interception;

import com.sdlcpro.springlens.model.jdbc.sql.SqlCategory;

final class SqlCategoryResolver {

    private SqlCategoryResolver() {
        throw new UnsupportedOperationException("SqlCategoryResolver is an utility class and cannot be instantiated");
    }

    public static SqlCategory resolve(String sql) {
        if (sql == null) {
            return SqlCategory.OTHER;
        }

        try {
            return resolveInternal(sql);
        } catch (Throwable throwable) {
            return SqlCategory.OTHER;
        }
    }

    private static SqlCategory resolveInternal(String sql) {
        // TODO: provide proper implementation to determine the actual sql category
        return SqlCategory.OTHER;
    }
}
