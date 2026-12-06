<%@ page import="java.util.List" %>
<%@ page import="com.sante.model.Patient" %>
<%@ page import="com.sante.web.Html" %>

<%@ include file="entete.jspf" %>

<h1>Patients</h1>

<p class="success">
    <%= Html.escape(request.getAttribute("message")) %>
</p>

<p>
    <a class="button"
       href="<%= request.getContextPath() %>/patients/nouveau">
        Ajouter un patient
    </a>
</p>

<table>
    <thead>
    <tr>
        <th>Identifiant</th>
        <th>Nom</th>
        <th>Prénom</th>
        <th>Actions</th>
    </tr>
    </thead>

    <tbody>
    <%
        List<Patient> patients =
                (List<Patient>) request.getAttribute("patients");

        for (Patient patient : patients) {
    %>

    <tr>
        <td><%= patient.getId() %></td>

        <td><%= Html.escape(patient.getNom()) %></td>

        <td><%= Html.escape(patient.getPrenom()) %></td>

        <td>
            <a href="<%= request.getContextPath() %>/patients/fiche?id=<%= patient.getId() %>">
                Voir
            </a>

            ·

            <a href="<%= request.getContextPath() %>/patients/modifier?id=<%= patient.getId() %>">
                Modifier
            </a>

            <form class="inline"
                  method="post"
                  action="<%= request.getContextPath() %>/patients/supprimer"
                  onsubmit="return confirm('Supprimer ce patient ?')">

                <input type="hidden"
                       name="id"
                       value="<%= patient.getId() %>">

                <input type="hidden"
                       name="csrf"
                       value="<%= Html.escape(session.getAttribute("csrf")) %>">

                <button type="submit">
                    Supprimer
                </button>
            </form>
        </td>
    </tr>

    <% } %>
    </tbody>
</table>

<%@ include file="pied.jspf" %>