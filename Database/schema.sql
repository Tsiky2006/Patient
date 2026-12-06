CREATE DATABASE IF NOT EXISTS sante
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

USE sante;

CREATE TABLE IF NOT EXISTS patient (
    id INT NOT NULL AUTO_INCREMENT,
    nom VARCHAR(100) NOT NULL,
    prenom VARCHAR(100) NOT NULL,
    date_naissance DATE NOT NULL,
    lieu_naissance VARCHAR(150),
    sexe VARCHAR(20) NOT NULL,
    adresse VARCHAR(255),
    telephone VARCHAR(30),
    PRIMARY KEY (id)
);

INSERT INTO patient (
    nom, prenom, date_naissance,
    lieu_naissance, sexe, adresse, telephone
) VALUES
('Rakoto', 'Soa', '2000-05-12',
 'Antananarivo', 'F', 'Analakely', '0000000001'),

('Rabe', 'Jean', '1995-09-20',
 'Antsirabe', 'M', 'Ambohipo', '0000000002'),

('Rasoa', 'Lala', '2002-02-08',
 'Toamasina', 'F', 'Ivandry', '0000000003');