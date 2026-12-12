package model;

import java.sql.Date;

public class Kehadiran {

    private int idKehadiran;
    private int idPendaftaran;
    private int pertemuan;
    private Date tanggal;
    private String status;
    private String keterangan;

    // hanya untuk tampilan tabel (hasil JOIN)
    private String nim;
    private String namaPeserta;
    private String namaKelas;
    private String namaKursus;

    public int getIdKehadiran() { return idKehadiran; }
    public void setIdKehadiran(int idKehadiran) { this.idKehadiran = idKehadiran; }

    public int getIdPendaftaran() { return idPendaftaran; }
    public void setIdPendaftaran(int idPendaftaran) {
        if (idPendaftaran <= 0) {
            throw new IllegalArgumentException("Peserta/pendaftaran wajib dipilih");
        }
        this.idPendaftaran = idPendaftaran;
    }

    public int getPertemuan() { return pertemuan; }
    public void setPertemuan(int pertemuan) {
        if (pertemuan < 1) {
            throw new IllegalArgumentException("Pertemuan minimal 1");
        }
        if (pertemuan > 100) {
            throw new IllegalArgumentException("Pertemuan maksimal 100");
        }
        this.pertemuan = pertemuan;
    }

    public Date getTanggal() { return tanggal; }
    public void setTanggal(Date tanggal) {
        if (tanggal == null) {
            throw new IllegalArgumentException("Tanggal wajib diisi");
        }
        this.tanggal = tanggal;
    }

    public String getStatus() { return status; }
    public void setStatus(String status) {
        String value = status == null ? "" : status.trim().toUpperCase();
        if (!("HADIR".equals(value) || "IZIN".equals(value)
                || "SAKIT".equals(value) || "ALPA".equals(value))) {
            throw new IllegalArgumentException("Status kehadiran tidak valid");
        }
        this.status = value;
    }

    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) {
        String value = keterangan == null ? "" : keterangan.trim();
        if (value.length() > 255) {
            throw new IllegalArgumentException("Keterangan maksimal 255 karakter");
        }
        // keterangan boleh kosong -> disimpan sebagai NULL
        this.keterangan = value.isEmpty() ? null : value;
    }

    public String getNim() { return nim; }
    public void setNim(String nim) { this.nim = nim; }

    public String getNamaPeserta() { return namaPeserta; }
    public void setNamaPeserta(String namaPeserta) { this.namaPeserta = namaPeserta; }

    public String getNamaKelas() { return namaKelas; }
    public void setNamaKelas(String namaKelas) { this.namaKelas = namaKelas; }

    public String getNamaKursus() { return namaKursus; }
    public void setNamaKursus(String namaKursus) { this.namaKursus = namaKursus; }
}