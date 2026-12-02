package com.quanlynhakhoa.dao.support;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import com.quanlynhakhoa.config.DatabaseConnection;
import com.quanlynhakhoa.exception.BusinessException;
import com.quanlynhakhoa.exception.DataAccessException;

/**
 * Hàm JDBC dùng chung: mở connection, transaction, bind tham số, query/update,
 * map ResultSet.
 */
public final class JdbcHelper {

    private JdbcHelper() {
    }

    /**
     * Việc chạy trên một kết nối.
     */
    public interface Viec<T> {

        T chay(Connection c) throws SQLException;
    }

    /**
     * Chuyển một dòng kết quả thành đối tượng.
     */
    public interface Mapper<T> {

        T map(ResultSet r) throws SQLException;
    }

    /**
     * Chạy việc chỉ đọc trên kết nối tự mở và đóng.
     */
    public static <T> T doc(Viec<T> viec) {
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            return viec.chay(c);
        } catch (SQLException e) {
            throw loiSQL(e);
        }
    }

    /**
     * Chạy việc ghi trong giao dịch: commit khi xong, rollback khi lỗi.
     */
    public static <T> T transaction(Viec<T> viec) {
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            boolean auto = c.getAutoCommit();
            c.setAutoCommit(false);
            Throwable loi = null;
            try {
                T result = viec.chay(c);
                c.commit();
                return result;
            } catch (SQLException | RuntimeException | Error e) {
                loi = e;
                try {
                    c.rollback();
                } catch (SQLException rollback) {
                    e.addSuppressed(rollback);
                }
                throw e;
            } finally {
                try {
                    c.setAutoCommit(auto);
                } catch (SQLException reset) {
                    if (loi != null) {
                        loi.addSuppressed(reset);
                    } else {
                        throw reset;
                    }
                }
            }
        } catch (SQLException e) {
            throw loiSQL(e);
        }
    }

    /**
     * Gán tham số cho câu lệnh SQL.
     */
    public static void bind(PreparedStatement ps, Object... args) throws SQLException {
        for (int i = 0; i < args.length; i++) {
            Object value = args[i] instanceof Enum<?> e ? e.name() : args[i];
            if (value instanceof LocalTime) {
                Connection connection = ps.getConnection();
                if (connection.isWrapperFor(com.microsoft.sqlserver.jdbc.ISQLServerConnection.class)) {
                    connection.unwrap(com.microsoft.sqlserver.jdbc.ISQLServerConnection.class)
                            .setSendTimeAsDatetime(false);
                }
                ps.setObject(i + 1, value, Types.TIME);
            } else if (value instanceof LocalDate) {
                ps.setObject(i + 1, value, Types.DATE);
            } else if (value instanceof LocalDateTime) {
                ps.setObject(i + 1, value, Types.TIMESTAMP);
            } else {
                ps.setObject(i + 1, value);
            }
        }
    }

    /**
     * Chạy câu lệnh ghi và trả số dòng bị ảnh hưởng.
     */
    public static int update(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setQueryTimeout(60);
            bind(ps, args);
            return ps.executeUpdate();
        }
    }

    /**
     * Chạy truy vấn và chuyển từng dòng thành đối tượng.
     */
    public static <T> List<T> query(Connection c, String sql, Mapper<T> mapper, Object... args)
            throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setQueryTimeout(60);
            bind(ps, args);
            try (ResultSet r = ps.executeQuery()) {
                List<T> rows = new ArrayList<>();
                while (r.next()) {
                    rows.add(mapper.map(r));
                }
                return rows;
            }
        }
    }

    /**
     * Lấy dòng đầu tiên của truy vấn, null nếu không có.
     */
    public static <T> T one(Connection c, String sql, Mapper<T> mapper, Object... args) throws SQLException {
        List<T> rows = query(c, sql, mapper, args);
        return rows.isEmpty() ? null : rows.getFirst();
    }

    /**
     * Kiểm tra truy vấn có trả về dòng nào không.
     */
    public static boolean exists(Connection c, String sql, Object... args) throws SQLException {
        return one(c, sql, r -> true, args) != null;
    }

    /**
     * Tạo mẫu tìm kiếm chứa từ khóa cho LIKE.
     */
    public static String tuKhoa(String value) {
        return "%" + (value == null ? "" : value.trim()) + "%";
    }

    /**
     * Đổi lỗi SQL thành lỗi nghiệp vụ hoặc lỗi truy cập dữ liệu.
     */
    public static RuntimeException loiSQL(SQLException e) {
        if (e.getErrorCode() == 2601 || e.getErrorCode() == 2627) {
            return new BusinessException("Dữ liệu bị trùng mã, số điện thoại, email hoặc tên đăng nhập.", e);
        }
        if (e.getErrorCode() == 547) {
            return new BusinessException("Dữ liệu không hợp lệ hoặc đang được sử dụng bởi bản ghi khác.", e);
        }
        return new DataAccessException("Không thể truy cập cơ sở dữ liệu.", e);
    }
}
