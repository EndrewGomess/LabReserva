<%@ page pageEncoding="UTF-8" %>
<%@ include file="_cabecalho.jspf" %>

<div class="card">
    <h1>Dashboard Administrativo</h1>
    <p class="muted" style="margin-bottom: 1rem;">
        Visão consolidada de uso dos laboratórios e sessões ativas.
    </p>

    <div class="kpi-grid">
        <div class="kpi">
            <div class="muted">Laboratórios Cadastrados</div>
            <div class="valor"><c:out value="${totalLabs}" /></div>
        </div>
        <div class="kpi">
            <div class="muted">Laboratórios Ativos</div>
            <div class="valor"><c:out value="${labsAtivos}" /></div>
        </div>
        <div class="kpi">
            <div class="muted">Usuários On-line</div>
            <div class="valor"><c:out value="${usuariosOnline}" /></div>
        </div>
    </div>

    <h2>Reservas por Status</h2>
    <table>
        <thead>
        <tr>
            <th>Status</th>
            <th>Quantidade</th>
        </tr>
        </thead>
        <tbody>
        <c:forEach items="${reservasPorStatus}" var="entry">
            <tr>
                <td><span class="badge badge-${entry.key}"><c:out value="${entry.key}" /></span></td>
                <td><c:out value="${entry.value}" /></td>
            </tr>
        </c:forEach>
        </tbody>
    </table>
</div>

<%@ include file="_rodape.jspf" %>
