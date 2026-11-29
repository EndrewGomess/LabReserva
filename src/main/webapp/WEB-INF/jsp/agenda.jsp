<%@ page pageEncoding="UTF-8" %>
<%@ include file="_cabecalho.jspf" %>

<div class="card">
    <div class="toolbar">
        <div>
            <h1>Agenda Semanal de Laboratórios</h1>
            <c:if test="${not empty labSelecionado}">
                <p class="muted">
                    <strong><c:out value="${labSelecionado.codigo}" /></strong> —
                    <c:out value="${labSelecionado.nome}" /> |
                    Capacidade: <c:out value="${labSelecionado.capacidade}" /> |
                    Recursos: <c:out value="${labSelecionado.recursos}" />
                </p>
            </c:if>
        </div>

        <form action="${pageContext.request.contextPath}/agenda" method="get" class="toolbar-group">
            <select name="lab" onchange="this.form.submit()">
                <c:forEach items="${laboratorios}" var="lab">
                    <option value="${lab.codigo}"
                            <c:if test="${labSelecionado.id == lab.id}">selected</c:if>>
                        <c:out value="${lab.codigo} - ${lab.nome}" />
                    </option>
                </c:forEach>
            </select>
            <input type="hidden" name="data" value="${semanaAtual}">
        </form>
    </div>

    <div class="toolbar">
        <div class="toolbar-group">
            <a class="btn btn-secondary btn-sm"
               href="${pageContext.request.contextPath}/agenda?lab=${labSelecionado.codigo}&data=${semanaAnterior}">&larr; Semana Anterior</a>
            <a class="btn btn-secondary btn-sm"
               href="${pageContext.request.contextPath}/agenda?lab=${labSelecionado.codigo}&data=${semanaAtual}">Semana Atual</a>
            <a class="btn btn-secondary btn-sm"
               href="${pageContext.request.contextPath}/agenda?lab=${labSelecionado.codigo}&data=${semanaProxima}">Próxima Semana &rarr;</a>
        </div>
        <span class="muted">Período: <c:out value="${semanaInicio}" /> a <c:out value="${semanaFim}" /></span>
    </div>

    <c:choose>
        <c:when test="${empty labSelecionado}">
            <p class="muted">Nenhum laboratório ativo encontrado.</p>
        </c:when>
        <c:otherwise>
            <div style="overflow-x: auto;">
                <table>
                    <thead>
                    <tr>
                        <th style="width: 120px;">Horário</th>
                        <c:forEach items="${diasSemana}" var="dia">
                            <th><c:out value="${dia.rotulo}" /></th>
                        </c:forEach>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach items="${grade}" var="linha">
                        <tr>
                            <td><strong><c:out value="${linha.horaLabel}" /></strong></td>
                            <c:forEach items="${linha.celulas}" var="cel">
                                <c:choose>
                                    <c:when test="${cel.status == 'LIVRE'}">
                                        <td class="slot-livre">
                                            <a href="${pageContext.request.contextPath}/reservas/nova?labId=${labSelecionado.id}&data=${cel.dataIso}&horaInicio=${cel.horaInicio}&horaFim=${cel.horaFim}">
                                                Livre · Reservar
                                            </a>
                                        </td>
                                    </c:when>
                                    <c:when test="${cel.status == 'PENDENTE'}">
                                        <td class="slot-pendente">
                                            <span class="badge badge-PENDENTE">PENDENTE</span><br>
                                            <small><c:out value="${cel.usuarioNome}" /></small>
                                        </td>
                                    </c:when>
                                    <c:otherwise>
                                        <td class="slot-confirmada">
                                            <span class="badge badge-CONFIRMADA">CONFIRMADA</span><br>
                                            <small><c:out value="${cel.usuarioNome}" /></small>
                                        </td>
                                    </c:otherwise>
                                </c:choose>
                            </c:forEach>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="_rodape.jspf" %>
