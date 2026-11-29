<%@ page pageEncoding="UTF-8" %>
<%@ include file="_cabecalho.jspf" %>

<div class="card">
    <h1>Nova Reserva de Laboratório</h1>
    <p class="muted" style="margin-bottom: 1rem;">
        Horário de funcionamento: segunda a sexta, 07:00 às 23:00 (horas cheias).
        <c:if test="${sessionScope.usuarioLogado.perfil == 'ALUNO'}">
            Limite de aluno: até 2h por reserva e no máximo 2 reservas futuras ativas (nascem PENDENTE).
        </c:if>
        <c:if test="${sessionScope.usuarioLogado.perfil == 'PROFESSOR'}">
            Limite de professor: até 4h por reserva (nascem CONFIRMADA, com opção recorrente).
        </c:if>
    </p>

    <form action="${pageContext.request.contextPath}/reservas/nova" method="post">
        <div class="form-grid">
            <div class="form-group">
                <label for="laboratorioId">Laboratório</label>
                <select id="laboratorioId" name="laboratorioId" required>
                    <option value="">Selecione...</option>
                    <c:forEach items="${laboratorios}" var="lab">
                        <option value="${lab.id}"
                                <c:if test="${formLabId == lab.id}">selected</c:if>>
                            <c:out value="${lab.codigo} - ${lab.nome} (cap. ${lab.capacidade})" />
                        </option>
                    </c:forEach>
                </select>
            </div>

            <div class="form-group">
                <label for="data">Data</label>
                <input type="date" id="data" name="data" required
                       value="<c:out value='${formData}' />">
            </div>

            <div class="form-group">
                <label for="horaInicio">Hora Início (7 a 22)</label>
                <input type="number" id="horaInicio" name="horaInicio" min="7" max="22" required
                       value="<c:out value='${not empty formHoraInicio ? formHoraInicio : 8}' />">
            </div>

            <div class="form-group">
                <label for="horaFim">Hora Fim (8 a 23)</label>
                <input type="number" id="horaFim" name="horaFim" min="8" max="23" required
                       value="<c:out value='${not empty formHoraFim ? formHoraFim : 10}' />">
            </div>

            <div class="form-group">
                <label for="participantes">Participantes</label>
                <input type="number" id="participantes" name="participantes" min="1" required
                       value="<c:out value='${not empty formParticipantes ? formParticipantes : 10}' />">
            </div>
        </div>

        <div class="form-group">
            <label for="finalidade">Finalidade (5 a 200 caracteres)</label>
            <textarea id="finalidade" name="finalidade" rows="3" maxlength="200" required><c:out value="${formFinalidade}" /></textarea>
        </div>

        <c:if test="${sessionScope.usuarioLogado.perfil == 'PROFESSOR' or sessionScope.usuarioLogado.perfil == 'ADMIN'}">
            <div class="card" style="background: #f9fafb;">
                <div class="form-grid">
                    <div class="form-group">
                        <label class="checkbox-inline">
                            <input type="checkbox" name="recorrente" value="true"
                                   <c:if test="${formRecorrente}">checked</c:if>>
                            Reserva recorrente semanal (tudo ou nada)
                        </label>
                    </div>
                    <div class="form-group">
                        <label for="semanas">Semanas (2 a 8)</label>
                        <input type="number" id="semanas" name="semanas" min="2" max="8"
                               value="<c:out value='${not empty formSemanas ? formSemanas : 2}' />">
                    </div>
                </div>
            </div>
        </c:if>

        <button type="submit" class="btn">Solicitar Reserva</button>
        <a href="${pageContext.request.contextPath}/agenda" class="btn btn-secondary">Voltar</a>
    </form>
</div>

<%@ include file="_rodape.jspf" %>
