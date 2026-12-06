package com.sante.repository;

import com.framework.annotation.Autowired;
import com.framework.annotation.Repository;
import com.sante.config.DatabaseConfig;
import com.sante.model.Patient;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import java.util.ArrayList;
import java.util.List;

@Repository
public class PatientRepository {

    @Autowired
    private DatabaseConfig database;

    private Patient read(ResultSet rs) throws SQLException {
        Patient patient = new Patient();

        patient.setId(rs.getInt("id"));
        patient.setNom(rs.getString("nom"));
        patient.setPrenom(rs.getString("prenom"));

        patient.setDate_naissance(
                rs.getDate("date_naissance").toString()
        );

        patient.setLieu_naissance(
                rs.getString("lieu_naissance")
        );

        patient.setSexe(rs.getString("sexe"));
        patient.setAdresse(rs.getString("adresse"));
        patient.setTelephone(rs.getString("telephone"));

        return patient;
    }

    public List<Patient> findAll() throws SQLException {
        List<Patient> patients = new ArrayList<>();

        String sql = "SELECT * FROM patient ORDER BY id";

        try (
                Connection connection = database.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql);
                ResultSet rs = statement.executeQuery()
        ) {
            while (rs.next()) {
                patients.add(read(rs));
            }
        }

        return patients;
    }

    public Patient findById(int id) throws SQLException {
        String sql = "SELECT * FROM patient WHERE id = ?";

        try (
                Connection connection = database.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            statement.setInt(1, id);

            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        }
    }

    private void fill(
            PreparedStatement statement,
            Patient patient
    ) throws SQLException {

        statement.setString(1, patient.getNom());
        statement.setString(2, patient.getPrenom());

        statement.setDate(
                3,
                Date.valueOf(patient.getDate_naissance())
        );

        statement.setString(4, patient.getLieu_naissance());
        statement.setString(5, patient.getSexe());
        statement.setString(6, patient.getAdresse());
        statement.setString(7, patient.getTelephone());
    }

    public void insert(Patient patient) throws SQLException {
        String sql =
                "INSERT INTO patient "
                + "(nom, prenom, date_naissance, lieu_naissance, "
                + "sexe, adresse, telephone) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (
                Connection connection = database.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(
                                sql,
                                Statement.RETURN_GENERATED_KEYS
                        )
        ) {
            fill(statement, patient);
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException(
                            "Identifiant genere absent."
                    );
                }

                patient.setId(keys.getInt(1));
            }
        }
    }

    public boolean update(Patient patient) throws SQLException {
        String sql =
                "UPDATE patient SET "
                + "nom = ?, prenom = ?, date_naissance = ?, "
                + "lieu_naissance = ?, sexe = ?, adresse = ?, "
                + "telephone = ? WHERE id = ?";

        try (
                Connection connection = database.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            fill(statement, patient);
            statement.setInt(8, patient.getId());

            return statement.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM patient WHERE id = ?";

        try (
                Connection connection = database.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {
            statement.setInt(1, id);

            return statement.executeUpdate() > 0;
        }
    }
}