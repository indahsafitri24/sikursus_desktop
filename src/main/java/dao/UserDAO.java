package dao;

import config.Database;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import model.User;
import model.UserProfile;
import util.PasswordUtil;

public class UserDAO {
    public User authenticate(String username, char[] password) throws SQLException {
        String sql = "SELECT id_user,username,password_hash,role,aktif FROM users WHERE username=? AND aktif=1";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && PasswordUtil.verify(password, rs.getString("password_hash"))) {
                    return new User(rs.getInt("id_user"), rs.getString("username"), rs.getString("role"), rs.getBoolean("aktif"));
                }
            }
        }
        return null;
    }

    public List<User> findAll() throws SQLException {
        List<User> out = new ArrayList<>();
        String sql = "SELECT id_user,username,role,aktif FROM users ORDER BY username";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) out.add(new User(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getBoolean(4)));
        }
        return out;
    }

    public void create(String username, char[] password, String role, boolean aktif) throws SQLException {
        String sql = "INSERT INTO users(username,password_hash,role,aktif) VALUES (?,?,?,?)";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, PasswordUtil.hash(password));
            ps.setString(3, role);
            ps.setBoolean(4, aktif);
            ps.executeUpdate();
        }
    }

    public boolean updateRoleStatus(int id, String role, boolean aktif) throws SQLException {
        String sql = "UPDATE users SET role=?,aktif=? WHERE id_user=?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, role); ps.setBoolean(2, aktif); ps.setInt(3, id);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean resetPassword(int id, char[] password) throws SQLException {
        String sql = "UPDATE users SET password_hash=? WHERE id_user=?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, PasswordUtil.hash(password)); ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement("DELETE FROM users WHERE id_user=?")) {
            ps.setInt(1, id); return ps.executeUpdate() > 0;
        }
    }

    // =====================================================================
    //  FITUR PROFIL SAYA (UAS I)
    // =====================================================================

    private static boolean profileColumnsReady = false;

    /** Membuat kolom profil otomatis jika SQL ALTER TABLE belum dijalankan. */
    public static synchronized void ensureProfileColumns() throws SQLException {

        if (profileColumnsReady) return;

        String[][] cols = {
            {"nama_lengkap", "VARCHAR(100) NULL"},
            {"email", "VARCHAR(120) NULL"},
            {"no_hp", "VARCHAR(25) NULL"},
            {"foto_profil", "MEDIUMBLOB NULL"}
        };

        String check = "SELECT COUNT(*) FROM information_schema.COLUMNS "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = ?";

        try (Connection c = Database.getConnection()) {

            for (String[] col : cols) {

                boolean exists;

                try (PreparedStatement ps = c.prepareStatement(check)) {
                    ps.setString(1, col[0]);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        exists = rs.getInt(1) > 0;
                    }
                }

                if (!exists) {
                    try (Statement st = c.createStatement()) {
                        st.executeUpdate("ALTER TABLE users ADD COLUMN " + col[0] + " " + col[1]);
                    }
                }
            }
        }

        profileColumnsReady = true;
    }

    public UserProfile findProfile(int idUser) throws SQLException {

        ensureProfileColumns();

        String sql = "SELECT id_user,username,role,aktif,nama_lengkap,email,no_hp,foto_profil "
                + "FROM users WHERE id_user=?";

        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, idUser);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return new UserProfile(
                            rs.getInt("id_user"),
                            rs.getString("username"),
                            rs.getString("role"),
                            rs.getBoolean("aktif"),
                            rs.getString("nama_lengkap"),
                            rs.getString("email"),
                            rs.getString("no_hp"),
                            rs.getBytes("foto_profil")
                    );
                }
            }
        }

        return null;
    }

    public boolean updateProfile(int idUser, String namaLengkap, String email, String noHp,
                                 boolean fotoChanged, byte[] foto) throws SQLException {

        ensureProfileColumns();

        String sql = fotoChanged
                ? "UPDATE users SET nama_lengkap=?,email=?,no_hp=?,foto_profil=? WHERE id_user=?"
                : "UPDATE users SET nama_lengkap=?,email=?,no_hp=? WHERE id_user=?";

        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setString(1, emptyToNull(namaLengkap));
            ps.setString(2, emptyToNull(email));
            ps.setString(3, emptyToNull(noHp));

            if (fotoChanged) {

                if (foto == null) {
                    ps.setNull(4, Types.BLOB);
                } else {
                    ps.setBytes(4, foto);
                }

                ps.setInt(5, idUser);

            } else {
                ps.setInt(4, idUser);
            }

            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Alur: cek password lama -> validasi password baru -> hash -> update database.
     * Pelanggaran validasi dilempar sebagai IllegalArgumentException.
     */
    public boolean changePassword(int idUser, char[] oldPass, char[] newPass, char[] confirmPass)
            throws SQLException {

        if (oldPass == null || oldPass.length == 0) {
            throw new IllegalArgumentException("Password lama wajib diisi.");
        }

        String stored = null;

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT password_hash FROM users WHERE id_user=?")) {

            ps.setInt(1, idUser);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) stored = rs.getString(1);
            }
        }

        if (stored == null) {
            throw new IllegalArgumentException("Akun tidak ditemukan.");
        }

        if (!PasswordUtil.verify(oldPass, stored)) {
            throw new IllegalArgumentException("Password lama salah.");
        }

        if (newPass == null || new String(newPass).trim().isEmpty()) {
            throw new IllegalArgumentException("Password baru tidak boleh kosong.");
        }

        if (confirmPass == null || !Arrays.equals(newPass, confirmPass)) {
            throw new IllegalArgumentException("Konfirmasi password baru tidak sama.");
        }

        if (PasswordUtil.verify(newPass, stored)) {
            throw new IllegalArgumentException("Password baru tidak boleh sama dengan password lama.");
        }

        String newHash = PasswordUtil.hash(newPass);

        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE users SET password_hash=? WHERE id_user=?")) {

            ps.setString(1, newHash);
            ps.setInt(2, idUser);

            return ps.executeUpdate() > 0;
        }
    }

    private static String emptyToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}