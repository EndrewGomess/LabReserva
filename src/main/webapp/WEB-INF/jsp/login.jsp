<%@ page pageEncoding="UTF-8" %>
<%@ include file="_cabecalho.jspf" %>

<div class="card card-login">
    <h1>Entrar no LabReserva</h1>
    <p class="muted" style="margin-bottom: 1rem;">Use seu e-mail institucional e senha.</p>

    <form action="${pageContext.request.contextPath}/login" method="post">
        <div class="form-group">
            <label for="email">E-mail</label>
            <input type="email" id="email" name="email" required
                   value="<c:out value='${not empty formEmail ? formEmail : emailLembrado}' />">
        </div>

        <div class="form-group">
            <label for="senha">Senha</label>
            <input type="password" id="senha" name="senha" required>
        </div>

        <div class="form-group">
            <label class="checkbox-inline">
                <input type="checkbox" name="lembrarEmail" value="true"
                       <c:if test="${not empty emailLembrado or formLembrarEmail}">checked</c:if>>
                Lembrar meu e-mail por 30 dias
            </label>
        </div>

        <button type="submit" class="btn" style="width: 100%;">Entrar</button>
    </form>
</div>

<%@ include file="_rodape.jspf" %>
