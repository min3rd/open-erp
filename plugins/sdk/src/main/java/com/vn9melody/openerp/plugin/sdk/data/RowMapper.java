package com.vn9melody.openerp.plugin.sdk.data;

import java.sql.ResultSet;
import java.sql.SQLException;

/** Maps the current row of a parameterized query to a typed value. */
@FunctionalInterface
public interface RowMapper<T> {

    T map(ResultSet row) throws SQLException;
}
