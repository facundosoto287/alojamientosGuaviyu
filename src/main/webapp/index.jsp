<%@ page pageEncoding="UTF-8" %><%-- La raíz de la aplicación (/) lleva a la página de Inicio. Redirección permanente: así los buscadores toman /inicio como la dirección buena --%>
<% response.setStatus(301); response.setHeader("Location", request.getContextPath() + "/inicio"); %>
