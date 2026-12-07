package com.sante.controller;

import com.framework.annotation.Autowired;
import com.framework.annotation.Controller;
import com.framework.annotation.Param;
import com.framework.annotation.Url;
import com.framework.annotation.WebApi;
import com.framework.core.Model;

import com.sante.model.Patient;
import com.sante.service.PatientService;

import java.util.List;

@Controller
public class PatientController {

    @Autowired
    private PatientService service;

    @Url("/")
    public String home(Model model) throws Exception {
        return list(model);
    }

    @Url("/patients")
    public String list(Model model) throws Exception {
        model.setAttribute("patients", service.findAll());
        return "patients/liste";
    }

    @Url("/patients/nouveau")
    public String form(Model model) {
        model.setAttribute("patient", new Patient());
        model.setAttribute("edition", false);
        return "patients/formulaire";
    }

    @Url("/patients/modifier")
    public String edit(
            @Param("id") int id,
            Model model
    ) throws Exception {
        try {
            model.setAttribute("patient", service.find(id));
            model.setAttribute("edition", true);
            return "patients/formulaire";
        } catch (IllegalArgumentException e) {
            return error(model, e.getMessage());
        }
    }

    @Url("/patients/fiche")
    public String detail(
            @Param("id") int id,
            Model model
    ) throws Exception {
        try {
            model.setAttribute("patient", service.find(id));
            return "patients/fiche";
        } catch (IllegalArgumentException e) {
            return error(model, e.getMessage());
        }
    }

    @Url("/patients/creer")
    public String create(
            Patient patient,
            Model model
    ) throws Exception {
        try {
            service.create(patient);
            model.setAttribute("message", "Patient ajoute.");
            return list(model);
        } catch (IllegalArgumentException e) {
            return invalid(patient, false, model, e);
        }
    }

    @Url("/patients/enregistrer")
    public String update(
            Patient patient,
            Model model
    ) throws Exception {
        try {
            service.update(patient);
            model.setAttribute("message", "Patient modifie.");
            return list(model);
        } catch (IllegalArgumentException e) {
            return invalid(patient, true, model, e);
        }
    }

    @Url("/patients/supprimer")
    public String delete(
            @Param("id") int id,
            Model model
    ) throws Exception {
        try {
            service.delete(id);
            model.setAttribute("message", "Patient supprime.");
            return list(model);
        } catch (IllegalArgumentException e) {
            return error(model, e.getMessage());
        }
    }

    @WebApi
    @Url("/api/patients")
    public List<Patient> getAll() throws Exception {
        return service.findAll();
    }

    // Route appelee par la fiche PHP apres le scan.
    // RequestFilter verifie le jeton avant cet appel.
    @WebApi
    @Url("/api/patient")
    public Patient getOne(
            @Param("id") int id
    ) throws Exception {
        return service.findOrNull(id);
    }

    private String invalid(
            Patient patient,
            boolean edition,
            Model model,
            IllegalArgumentException exception
    ) {
        model.setAttribute("patient", patient);
        model.setAttribute("edition", edition);
        model.setAttribute("erreur", exception.getMessage());
        return "patients/formulaire";
    }

    private String error(Model model, String message) {
        model.setAttribute("erreur", message);
        return "patients/erreur";
    }
}