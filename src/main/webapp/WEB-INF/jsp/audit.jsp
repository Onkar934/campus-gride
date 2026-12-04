<%@ page contentType="text/html;charset=UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="sec" uri="http://www.springframework.org/security/tags" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Audit log" active="audit" sub="The latest 200 actions.">
<section class="card scroll"><table class="list">
  <thead><tr><th>When</th><th>User</th><th>Action</th><th>Detail</th></tr></thead>
  <tbody><c:forEach items="${logs}" var="l"><tr><td class="num" style="white-space:nowrap">${l.at.format(fmt)}</td><td><c:out value="${l.username}"/></td><td><c:out value="${l.action}"/></td><td style="overflow-wrap:anywhere"><c:out value="${l.detail}"/></td></tr></c:forEach></tbody>
</table></section>
</t:layout>
