package dao;

import java.sql.Connection;
import java.sql.SQLException;


public abstract class BaseDao {

    protected boolean isDuplicateKey(SQLException e) {
        return e.getErrorCode() == 1062;
    }

    protected void rollback(Connection conn) {
        if (conn == null) {
            return;
        }
        try {
            conn.rollback();
        } catch (SQLException ignored) {
            // Abaikan jika rollback gagal.
        }
    }

    protected void close(Connection conn) {
        if (conn == null) {
            return;
        }
        try {
            conn.close();
        } catch (SQLException ignored) {
            // Abaikan jika koneksi sudah tertutup.
        }
    }
}
