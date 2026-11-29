<%@ page pageEncoding="UTF-8" %>
<%@ include file="_cabecalho.jspf" %>

<div class="card">
    <h1>Reservas Pendentes de Aprovação</h1>

    <c:choose>
        <c:when test="${empty pendentes}">
            <p class="muted">Nenhuma reserva pendente no momento.</p>
        </c:when>
        <c:otherwise>
            <table>
                <thead>
                <tr>
                    <th>#</th>
                    <th>Solicitante</th>
                    <th>Laboratório</th>
                    <th>Data</th>
                    <th>Horário</th>
                    <th>Part.</th>
                    <th>Finalidade</th>
                    <th>Ações</th>
                </tr>
                </thead>
                <tbody>
                <c:forEach items="${pendentes}" var="r">
                    <tr>
                        <td><c:out value="${r.id}" /></td>
                        <td><c:out value="${r.usuarioNome}" /></td>
                        <td><c:out value="${r.laboratorioCodigo} - ${r.laboratorioNome}" /></td>
                        <td><c:out value="${r.data}" /></td>
                        <td><c:out value="${r.horaInicio}:00 - ${r.horaFim}:00" /></td>
                        <td><c:out value="${r.participantes}" /></td>
                        <td><c:out value="${r.finalidade}" /></td>
                        <td>
                            <form action="${pageContext.request.contextPath}/admin/pendentes" method="post" style="display:inline;">
                                <input type="hidden" name="reservaId" value="${r.id}">
                                <input type="hidden" name="acao" value="aprovar">
                                <button type="submit" class="btn btn-success btn-sm">Aprovar</button>
                            </form>
                            <form action="${pageContext.request.contextPath}/admin/pendentes" method="post" style="display:inline;">
                                <input type="hidden" name="reservaId" value="${r.id}">
                                <input type="hidden" name="acao" value="recusar">
                                <button type="submit" class="btn btn-danger btn-sm">Recusar</button>
                            </form>
                        </td>
                    </tr>
                </c:forEach>
                </tbody>
            </table>
        </c:otherwise>
    </c:choose>
</div>

<%@ include file="_rodape.jspf" %>
