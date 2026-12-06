package com.sante.service;

import com.framework.annotation.Autowired;
import com.sante.model.Patient;
import com.sante.repository.PatientRepository;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public class PatientService {

    @Autowired
    private PatientRepository repository;

    public List<Patient> findAll() throws SQLException {
        return repository.findAll();
    }

    public Patient findOrNull(int id) throws SQLException {
        if (id <= 0) {
            return null;
        }

        return repository.findById(id);
    }

    public Patient find(int id) throws SQLException {
        Patient patient = findOrNull(id);

        if (patient == null) {
            throw new IllegalArgumentException(
                    "Patient introuvable."
            );
        }

        return patient;
    }

    private String text(
            String value,
            String label,
            int max,
            boolean required
    ) {
        String result = value == null ? "" : value.trim();

        if (required && result.isEmpty()) {
            throw new IllegalArgumentException(
                    label + " obligatoire."
            );
        }

        if (result.length() > max) {
            throw new IllegalArgumentException(
                    label + " : maximum " + max + " caracteres."
            );
        }

        return result;
    }

    public void validate(Patient patient) {
        patient.setNom(
                text(patient.getNom(), "Nom", 100, true)
        );

        patient.setPrenom(
                text(patient.getPrenom(), "Prenom", 100, true)
        );

        patient.setLieu_naissance(
                text(
                        patient.getLieu_naissance(),
                        "Lieu de naissance",
                        150,
                        false
                )
        );

        patient.setAdresse(
                text(patient.getAdresse(), "Adresse", 255, false)
        );

        patient.setTelephone(
                text(
                        patient.getTelephone(),
                        "Telephone",
                        30,
                        false
                )
        );

        if (!"F".equals(patient.getSexe())
                && !"M".equals(patient.getSexe())) {
            throw new IllegalArgumentException(
                    "Choisissez F ou M pour le sexe."
            );
        }

        try {
            String value = patient.getDate_naissance();

            LocalDate date = LocalDate.parse(
                    value == null ? "" : value
            );

            if (date.isAfter(LocalDate.now())) {
                throw new IllegalArgumentException(
                        "La date de naissance ne peut pas etre future."
                );
            }

            if (date.getYear() < 1000) {
                throw new IllegalArgumentException(
                        "Annee de naissance invalide."
                );
            }

            patient.setDate_naissance(date.toString());

        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Date de naissance invalide : AAAA-MM-JJ."
            );
        }
    }

    public void create(Patient patient) throws SQLException {
        validate(patient);
        patient.setId(null);

        repository.insert(patient);
    }

    public void update(Patient patient) throws SQLException {
        if (patient.getId() == null) {
            throw new IllegalArgumentException(
                    "Identifiant manquant."
            );
        }

        find(patient.getId());
        validate(patient);

        repository.update(patient);
    }

    public void delete(int id) throws SQLException {
        find(id);
        repository.delete(id);
    }
}