<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Cabecera para buscadores y redes sociales. Los datos los arma la clase Seo en cada servlet. --%>
<title><c:out value="${seo.titulo}"/></title>
    <meta name="description" content="<c:out value='${seo.descripcion}'/>">
    <link rel="canonical" href="<c:out value='${seo.url}'/>">
    <meta property="og:type" content="website">
    <meta property="og:locale" content="es_UY">
    <meta property="og:site_name" content="Alojamientos Guaviyú">
    <meta property="og:title" content="<c:out value='${seo.titulo}'/>">
    <meta property="og:description" content="<c:out value='${seo.descripcion}'/>">
    <meta property="og:url" content="<c:out value='${seo.url}'/>">
    <meta property="og:image" content="<c:out value='${seo.imagen}'/>">
    <meta name="twitter:card" content="summary_large_image">
<c:if test="${not empty seo.datos}">
    <script type="application/ld+json">${seo.datos}</script>
</c:if>
