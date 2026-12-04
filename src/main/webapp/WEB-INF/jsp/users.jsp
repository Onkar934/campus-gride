<%@ page contentType="text/html;charset=UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="sec" uri="http://www.springframework.org/security/tags" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Users" active="users" script="users">
<jsp:attribute name="actions"><button class="btn" id="new" type="button">Add user</button></jsp:attribute>
<jsp:body>
<section class="card scroll"><div id="list"></div></section>
<dialog id="dlg"><form id="form"><h2></h2>
  <label>Username<input name="username" maxlength="40" required autocomplete="off"></label>
  <label>Full name<input name="fullName" maxlength="80" required></label>
  <label>Password<input name="password" type="password" minlength="8" maxlength="64" autocomplete="new-password"></label>
  <label>Role<select name="role"><c:forEach items="${roles}" var="r"><option value="${r.id}" data-color="${r.color}"><c:out value="${r.label}"/></option></c:forEach></select></label>
  <label>Department (limits what a HOD may edit)<select name="department"><option value="">None</option><c:forEach items="${departments}" var="o"><option value="${o.id}"><c:out value="${o.name}"/></option></c:forEach></select></label>
  <label>Linked faculty<select name="faculty"><option value="">None</option><c:forEach items="${faculty}" var="o"><option value="${o.id}"><c:out value="${o.name}"/></option></c:forEach></select></label>
  <label>Linked section (students)<select name="section"><option value="">None</option><c:forEach items="${sections}" var="o"><option value="${o.id}"><c:out value="${o.name}"/></option></c:forEach></select></label>
  <label class="check"><input type="checkbox" name="enabled" checked>Can sign in</label>
  <div class="row"><button class="btn soft" type="button" data-close>Cancel</button><button class="btn">Save user</button></div>
</form></dialog>
</jsp:body>
</t:layout>
