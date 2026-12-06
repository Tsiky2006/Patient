<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="com.sante.model.Patient" %>
<%@ page import="com.sante.web.Html" %>

<%
    Patient patient = (Patient) request.getAttribute("patient");

    if (patient == null) {
        patient = new Patient();
    }

    boolean edition = Boolean.TRUE.equals(
        request.getAttribute("edition")
    );

    String contexte = request.getContextPath();

    String action = contexte + (
        edition ? "/patients/enregistrer" : "/patients/creer"
    );

    String erreur = (String) request.getAttribute("erreur");

    // Jeton cree par RequestFilter pour la session courante.
    String csrf = (String) session.getAttribute("csrf");
%>

<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">

    <title>Formulaire patient</title>

    <style>
        * {
            box-sizing: border-box;
        }

        body {
            margin: 0;
            padding: 24px;
            font-family: Arial, sans-serif;
            background: #f5f7fb;
            color: #172b4d;
        }

        main {
            max-width: 850px;
            margin: auto;
        }

        form {
            padding: 28px;
            background: white;
            border: 1px solid #e2e8f0;
            border-radius: 16px;
        }

        .champ {
            margin-bottom: 22px;
        }

        label {
            display: block;
            margin-bottom: 10px;
            font-weight: bold;
        }

        input, select {
            width: 100%;
            padding: 15px;
            border: 1px solid #cbd5e1;
            border-radius: 10px;
            font: inherit;
            background: white;
        }

        input:focus, select:focus {
            outline: 2px solid #93c5fd;
            border-color: #2563eb;
        }

        button {
            padding: 15px 22px;
            border: none;
            border-radius: 10px;
            background: #2563eb;
            color: white;
            font-size: 16px;
            cursor: pointer;
        }

        .actions {
            display: flex;
            flex-wrap: wrap;
            align-items: center;
            gap: 20px;
        }

        a {
            color: #2563eb;
        }

        .erreur {
            padding: 16px;
            margin-bottom: 20px;
            background: #fef2f2;
            color: #991b1b;
            border-radius: 10px;
        }

        .version {
            color: #64748b;
            font-size: 14px;
        }
    </style>
</head>

<body>
<main>
    <h1><%= edition ? "Modifier un patient" : "Nouveau patient" %></h1>

    <p class="version">Formulaire patient</p>

    <% if (erreur != null && !erreur.isBlank()) { %>
        <div class="erreur" role="alert">
            <%= Html.escape(erreur) %>
        </div>
    <% } %>

    <form method="post"
          action="<%= action %>"
          accept-charset="UTF-8">

        <input type="hidden"
               name="csrf"
               value="<%= Html.escape(csrf) %>">

        <% if (edition && patient.getId() != null) { %>
            <input type="hidden"
                   name="id"
                   value="<%= patient.getId() %>">
        <% } %>

        <div class="champ">
            <label for="nom">Nom</label>
            <input type="text"
                   id="nom"
                   name="nom"
                   maxlength="100"
                   value="<%= Html.escape(patient.getNom()) %>"
                   required>
        </div>

        <div class="champ">
            <label for="prenom">Pr&eacute;nom</label>
            <input type="text"
                   id="prenom"
                   name="prenom"
                   maxlength="100"
                   value="<%= Html.escape(patient.getPrenom()) %>"
                   required>
        </div>

        <div class="champ">
            <label for="date_naissance">Date de naissance</label>
            <input type="date"
                   id="date_naissance"
                   name="date_naissance"
                   value="<%= Html.escape(patient.getDate_naissance()) %>"
                   required>
        </div>

        <div class="champ">
            <label for="lieu_naissance">Lieu de naissance</label>
            <input type="text"
                   id="lieu_naissance"
                   name="lieu_naissance"
                   maxlength="150"
                   value="<%= Html.escape(patient.getLieu_naissance()) %>">
        </div>

        <div class="champ">
            <label for="sexe">Sexe</label>
            <select id="sexe" name="sexe" required>
                <option value="">Choisir</option>

                <option value="M"
                    <%= "M".equals(patient.getSexe()) ? "selected" : "" %>>
                    Masculin
                </option>

                <option value="F"
                    <%= "F".equals(patient.getSexe()) ? "selected" : "" %>>
                    F&eacute;minin
                </option>
            </select>
        </div>

        <div class="champ">
            <label for="adresse">Adresse</label>
            <input type="text"
                   id="adresse"
                   name="adresse"
                   maxlength="255"
                   value="<%= Html.escape(patient.getAdresse()) %>">
        </div>

        <div class="champ">
            <label for="telephone">T&eacute;l&eacute;phone</label>
            <input type="tel"
                   id="telephone"
                   name="telephone"
                   maxlength="30"
                   value="<%= Html.escape(patient.getTelephone()) %>">
        </div>

        <div class="actions">
            <button type="submit">Enregistrer</button>

            <a href="<%= contexte %>/patients">
                Retour &agrave; la liste
            </a>
        </div>
    </form>
</main>
</body>
</html>