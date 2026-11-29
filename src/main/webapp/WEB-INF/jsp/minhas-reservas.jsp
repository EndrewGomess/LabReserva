<%@ page pageEncoding="UTF-8" %>
<%@ include file="_cabecalho.jspf" %>

<div class="card">
    <div class="toolbar">
        <h1>Minhas Reservas</h1>
        <a href="${pageContext.request.contextPath}/reservas/nova" class="btn btn-sm">+ Nova Reserva</a>
    </div>

    <c:choose>
        <c:when test="${empty reservas}">
            <p class="muted">Você ainda não possui reservas registradas.</p>
        </c:when>
        <c:otherwise>
            <table>
                <thead>
                <tr>
                    <th>#</th>
                    <th>Laboratório</th>
                    <th>Data</th>
                    <th>Horário</th>
                    <th>Part.</th>
                    <th>Finalidade</th>
                    <th>Recorrência</th>
                    <th>Status</th>
                    <th>Ação</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach items="${reservas}" var="r">
                    <tr>
                        <td><c:out value="${r.id}" /></td>
                        <td><c:out value="${r.laboratorioCodigo} - ${r.laboratorioNome}" /></td>
                        <td><c:out value="${r.data}" /></td>
                        <td><c:out value="${r.horaInicio}:00 - ${r.horaFim}:00" /></td>
                        <td><c:out value="${r.participantes}" /></td>
                        <td><c:out value="${r.finalidade}" /></td>
                        <td>
                            <c:choose>
                                <c:when test="${not empty r.grupoRecorrencia}">
                                    <c:out value="${r.grupoRecorrencia}" />
                                </c:when>
                                <c:otherwise>-</c:otherwise>
                            </c:choose>
                        </td>
                        <td><span class="badge badge-${r.status}"><c:out value="${r.status}" /></span></td>
                        <td>
                            <c:if test="${cancelaveis[r.id]}">
                                <form action="${pageContext.request.contextPath}/minhas-reservas" method="post" style="display:inline;">
                                    <input type="hidden" name="reservaId" value="${r.id}">
                                    <button type="submit" class="btn btn-danger btn-sm">Cancelar</button>
                                </form>
                            </c:if>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="_rodape.jspf" %>
