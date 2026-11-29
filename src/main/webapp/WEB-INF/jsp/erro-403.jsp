<%@ page pageEncoding="UTF-8" %>
<%@ include file="_cabecalho.jspf" %>

<div class="card">
    <h1>403 — Acesso Negado</h1>
    <p>Você não possui permissão para acessar este recurso administrativo.</p>
    <p style="margin-top: 1rem;">
        <a href="${pageContext.request.contextPath}/agenda" class="btn">Voltar à Agenda</a>
    </p>
</div>

<%@ include file="_rodape.jspf" %>
