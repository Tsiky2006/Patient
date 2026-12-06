<%@ include file="entete.jspf" %>

<h1>Opération impossible</h1>

<p class="error">
    <%= Html.escape(request.getAttribute("erreur")) %>
</p>

<%@ include file="pied.jspf" %>