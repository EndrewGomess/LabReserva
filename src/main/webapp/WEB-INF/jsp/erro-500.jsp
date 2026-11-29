<%@ page pageEncoding="UTF-8" %>
<%@ include file="_cabecalho.jspf" %>

<div class="card">
    <h1>500 — Erro Interno do Servidor</h1>
    <p>Ocorreu uma falha inesperada ao processar sua solicitação. Tente novamente em instantes.</p>
    <p style="margin-top: 1rem;">
        <a href="${pageContext.request.contextPath}/agenda" class="btn">Voltar à Agenda</a>
    </p>
</div>

<%@ include file="_rodape.jspf" %>
