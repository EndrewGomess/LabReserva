<%@ page pageEncoding="UTF-8" %>
<%@ include file="_cabecalho.jspf" %>

<div class="card">
    <h1>404 — Página Não Encontrada</h1>
    <p>O endereço solicitado não existe no LabReserva.</p>
    <p style="margin-top: 1rem;">
        <a href="${pageContext.request.contextPath}/agenda" class="btn">Ir para a Agenda</a>
    </p>
</div>

<%@ include file="_rodape.jspf" %>
