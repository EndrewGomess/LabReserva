<%@ page pageEncoding="UTF-8" %>
<%@ include file="_cabecalho.jspf" %>

<div class="card">
    <h1>
        <c:choose>
            <c:when test="${not empty formId}">Editar Laboratório</c:when>
            <c:otherwise>Cadastrar Laboratório</c:otherwise>
        </c:choose>
    </h1>

    <form action="${pageContext.request.contextPath}/admin/laboratorios" method="post">
        <input type="hidden" name="id" value="<c:out value='${formId}' />">

        <div class="form-grid">
            <div class="form-group">
                <label for="codigo">Código (ex.: LAB05)</label>
                <input type="text" id="codigo" name="codigo" maxlength="20" required
                       value="<c:out value='${formCodigo}' />">
            </div>

            <div class="form-group">
                <label for="nome">Nome</label>
                <input type="text" id="nome" name="nome" maxlength="120" required
                       value="<c:out value='${formNome}' />">
            </div>

            <div class="form-group">
                <label for="capacidade">Capacidade</label>
                <input type="number" id="capacidade" name="capacidade" min="1" max="500" required
                       value="<c:out value='${not empty formCapacidade ? formCapacidade : 20}' />">
            </div>
        </div>

        <div class="form-group">
            <label for="recursos">Recursos</label>
            <input type="text" id="recursos" name="recursos" maxlength="255" required
                   value="<c:out value='${formRecursos}' />">
        </div>

        <div class="form-group">
            <label class="checkbox-inline">
                <input type="checkbox" name="ativo" value="true"
                       <c:if test="${empty formId or formAtivo}">checked</c:if>>
                Laboratório ativo para reservas
            </label>
        </div>

        <button type="submit" class="btn">Salvar Laboratório</button>
        <c:if test="${not empty formId}">
            <a href="${pageContext.request.contextPath}/admin/laboratorios" class="btn btn-secondary">Cancelar Edição</a>
        </c:if>
    </form>
</div>

<div class="card">
    <h2>Laboratórios Cadastrados</h2>
    <table>
        <thead>
        <tr>
            <th>Código</th>
            <th>Nome</th>
            <th>Capacidade</th>
            <th>Recursos</th>
            <th>Status</th>
            <th>Ações</th>
        </tr>
        </thead>
        <tbody>
        <c:forEach items="${laboratorios}" var="lab">
            <tr>
                <td><strong><c:out value="${lab.codigo}" /></strong></td>
                <td><c:out value="${lab.nome}" /></td>
                <td><c:out value="${lab.capacidade}" /></td>
                <td><c:out value="${lab.recursos}" /></td>
                <td>
                    <c:choose>
                        <c:when test="${lab.ativo}">
                            <span class="badge badge-CONFIRMADA">Ativo</span>
                        </c:when>
                        <c:otherwise>
                            <span class="badge badge-CANCELADA">Inativo</span>
                        </c:otherwise>
                    </c:choose>
                </td>
                <td>
                    <a href="${pageContext.request.contextPath}/admin/laboratorios?editar=${lab.id}"
                       class="btn btn-secondary btn-sm">Editar</a>
                    <form action="${pageContext.request.contextPath}/admin/laboratorios" method="post" style="display:inline;">
                        <input type="hidden" name="acao" value="alternarAtivo">
                        <input type="hidden" name="id" value="${lab.id}">
                        <input type="hidden" name="ativo" value="${not lab.ativo}">
                        <button type="submit" class="btn btn-sm <c:out value='${lab.ativo ? "btn-danger" : "btn-success"}' />">
                            <c:out value="${lab.ativo ? 'Desativar' : 'Ativar'}" />
                        </button>
                    </form>
                </td>
            </tr>
        </c:forEach>
        </tbody>
    </table>
</div>

<%@ include file="_rodape.jspf" %>
