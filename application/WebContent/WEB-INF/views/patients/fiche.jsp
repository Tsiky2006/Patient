<%@ page import="com.sante.model.Patient" %>
<%@ page import="com.sante.config.AppConfig" %>
<%@ page import="java.nio.file.Files" %>
<%@ page import="com.sante.web.Html" %>

<%@ include file="entete.jspf" %>

<%
    Patient patient =
            (Patient) request.getAttribute("patient");
%>

<h1>Patient n° <%= patient.getId() %></h1>

<dl>
    <dt>Nom</dt>
    <dd><%= Html.escape(patient.getNom()) %></dd>

    <dt>Prénom</dt>
    <dd><%= Html.escape(patient.getPrenom()) %></dd>

    <dt>Date de naissance</dt>
    <dd><%= Html.escape(patient.getDate_naissance()) %></dd>

    <dt>Lieu de naissance</dt>
    <dd><%= Html.escape(patient.getLieu_naissance()) %></dd>

    <dt>Sexe</dt>
    <dd><%= Html.escape(patient.getSexe()) %></dd>

    <dt>Adresse</dt>
    <dd><%= Html.escape(patient.getAdresse()) %></dd>

    <dt>Téléphone</dt>
    <dd><%= Html.escape(patient.getTelephone()) %></dd>
</dl>

<h2>QR code du patient</h2>

<%
    if (Files.isRegularFile(
            AppConfig.qrPath(patient.getId())
    )) {
%>

<img width="300"
     height="300"
     alt="QR code du patient"
     src="<%= request.getContextPath() %>/assets/qrcode?id=<%= patient.getId() %>">

<p>
    Scanne ce QR code avec ton téléphone pour ouvrir
    les informations du patient en JSON.
</p>

<% } else { %>

<p>
    QR code pas encore généré.
    Lance le programme autonome, puis actualise cette page.
</p>

<% } %>

<%@ include file="pied.jspf" %>