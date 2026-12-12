package dao;

import config.Database;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import model.Kehadiran;
import util.LookupItem;

public class KehadiranDAO {

    // SELECT dasar: kehadiran + data peserta, kelas, dan kursus (JOIN)
    private static final String SELECT_DASAR =
            "SELECT h.id_kehadiran, h.id_pendaftaran, h.pertemuan, h.tanggal, "
            + "h.status, h.keterangan, "
            + "ps.nim, ps.nama AS nama_peserta, k.nama_kelas, kr.nama_kursus "
            + "FROM kehadiran h "
            + "JOIN pendaftaran p ON p.id_pendaftaran = h.id_pendaftaran "
            + "JOIN peserta ps ON ps.id_peserta = p.id_peserta "
            + "JOIN kelas k ON k.id_kelas = p.id_kelas "
            + "JOIN kursus kr ON kr.id_kursus = k.id_kursus ";

    private Kehadiran map(ResultSet r) throws SQLException {
        Kehadiran x = new Kehadiran();
        x.setIdKehadiran(r.getInt("id_kehadiran"));
        x.setIdPendaftaran(r.getInt("id_pendaftaran"));
        x.setPertemuan(r.getInt("pertemuan"));
        x.setTanggal(r.getDate("tanggal"));
        x.setStatus(r.getString("status"));
        x.setKeterangan(r.getString("keterangan"));
        x.setNim(r.getString("nim"));
        x.setNamaPeserta(r.getString("nama_peserta"));
        x.setNamaKelas(r.getString("nama_kelas"));
        x.setNamaKursus(r.getString("nama_kursus"));
        return x;
    }

    private void bind(PreparedStatement p, Kehadiran x) throws SQLException {
        p.setInt(1, x.getIdPendaftaran());
        p.setInt(2, x.getPertemuan());
        p.setDate(3, x.getTanggal());
        p.setString(4, x.getStatus());
        if (x.getKeterangan() == null) {
            p.setNull(5, Types.VARCHAR);
        } else {
            p.setString(5, x.getKeterangan());
        }
    }

    public boolean insert(Kehadiran x) throws SQLException {
        String sql = "INSERT INTO kehadiran "
                + "(id_pendaftaran, pertemuan, tanggal, status, keterangan) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            bind(p, x);
            return p.executeUpdate() == 1;
        }
    }

    public boolean update(Kehadiran x) throws SQLException {
        String sql = "UPDATE kehadiran SET id_pendaftaran = ?, pertemuan = ?, "
                + "tanggal = ?, status = ?, keterangan = ? "
                + "WHERE id_kehadiran = ?";
        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            bind(p, x);
            p.setInt(6, x.getIdKehadiran());
            return p.executeUpdate() > 0;
        }
    }

    public boolean delete(int idKehadiran) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "DELETE FROM kehadiran WHERE id_kehadiran = ?")) {
            p.setInt(1, idKehadiran);
            return p.executeUpdate() > 0;
        }
    }

    public List<Kehadiran> findAll() throws SQLException {
        return search("");
    }

    /** Cari berdasarkan NIM, nama, kelas, kursus, status, keterangan, atau nomor pertemuan. */
    public List<Kehadiran> search(String q) throws SQLException {
        List<Kehadiran> hasil = new ArrayList<>();
        String sql = SELECT_DASAR
                + "WHERE ps.nim LIKE ? OR ps.nama LIKE ? OR k.nama_kelas LIKE ? "
                + "OR kr.nama_kursus LIKE ? OR h.status LIKE ? "
                + "OR h.keterangan LIKE ? OR CAST(h.pertemuan AS CHAR) LIKE ? "
                + "ORDER BY h.tanggal DESC, h.id_kehadiran DESC";
        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            String like = "%" + (q == null ? "" : q.trim()) + "%";
            for (int i = 1; i <= 7; i++) {
                p.setString(i, like);
            }
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    hasil.add(map(r));
                }
            }
        }
        return hasil;
    }

    /** Satu data kehadiran, atau null jika tidak ditemukan. */
    public Kehadiran findById(int idKehadiran) throws SQLException {
        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(
                     SELECT_DASAR + "WHERE h.id_kehadiran = ?")) {
            p.setInt(1, idKehadiran);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? map(r) : null;
            }
        }
    }

    /**
     * Apakah pertemuan ini sudah tercatat untuk pendaftaran tersebut?
     * kecualiId = id baris yang sedang diubah (0 untuk data baru).
     */
    public boolean pertemuanSudahAda(int idPendaftaran, int pertemuan, int kecualiId)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM kehadiran "
                + "WHERE id_pendaftaran = ? AND pertemuan = ? AND id_kehadiran <> ?";
        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, idPendaftaran);
            p.setInt(2, pertemuan);
            p.setInt(3, kecualiId);
            try (ResultSet r = p.executeQuery()) {
                return r.next() && r.getInt(1) > 0;
            }
        }
    }

    /** Nomor pertemuan berikutnya untuk pendaftaran ini (saran otomatis di form). */
    public int nextPertemuan(int idPendaftaran) throws SQLException {
        String sql = "SELECT COALESCE(MAX(pertemuan), 0) + 1 "
                + "FROM kehadiran WHERE id_pendaftaran = ?";
        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, idPendaftaran);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? r.getInt(1) : 1;
            }
        }
    }

    /**
     * Isi combo Peserta/Pendaftaran: pendaftaran yang tidak BATAL, ditambah
     * pendaftaran yang sudah punya catatan kehadiran (agar data lama tetap bisa diedit).
     */
    public List<LookupItem> lookupPendaftaran() throws SQLException {
        List<LookupItem> hasil = new ArrayList<>();
        String sql = "SELECT p.id_pendaftaran, ps.nim, ps.nama, k.nama_kelas "
                + "FROM pendaftaran p "
                + "JOIN peserta ps ON ps.id_peserta = p.id_peserta "
                + "JOIN kelas k ON k.id_kelas = p.id_kelas "
                + "WHERE p.status <> 'BATAL' "
                + "OR p.id_pendaftaran IN (SELECT id_pendaftaran FROM kehadiran) "
                + "ORDER BY p.id_pendaftaran DESC";
        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql);
             ResultSet r = p.executeQuery()) {
            while (r.next()) {
                hasil.add(new LookupItem(
                        r.getInt(1),
                        "#" + r.getInt(1) + " - " + r.getString(2) + " "
                                + r.getString(3) + " / " + r.getString(4)));
            }
        }
        return hasil;
    }
}