<%@ page contentType="text/html;charset=UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="sec" uri="http://www.springframework.org/security/tags" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Profile" active="profile" script="profile">
<section class="card" style="max-width:460px">
  <p><strong><c:out value="${me.fullName}"/></strong><br><span class="muted"><c:out value="${me.username}"/></span><br><span class="chip" style="--c:${me.roleColor}"><c:out value="${me.roleLabel}"/></span></p>
  <form id="pw" style="display:grid;gap:14px">
    <h2 style="margin:8px 0 0">Change password</h2>
    <label>Current password<input type="password" name="current" required autocomplete="current-password"></label>
    <label>New password (8 characters or more)<input type="password" name="next" minlength="8" maxlength="64" required autocomplete="new-password"></label>
    <button class="btn">Change password</button>
  </form>
</section>
</t:layout>
