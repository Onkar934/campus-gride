<%@ page contentType="text/html;charset=UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="sec" uri="http://www.springframework.org/security/tags" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Roles and permissions" active="roles" script="roles" sub="Changes apply at once, even to people already signed in.">
<section class="card scroll">
<table class="list matrix">
  <thead><tr><th>Permission</th><c:forEach items="${roles}" var="r"><th class="role"><span class="chip" style="--c:${r.color}"><c:out value="${r.label}"/></span></th></c:forEach></tr></thead>
  <tbody>
  <c:forEach items="${groups}" var="g">
    <tr class="grp"><td colspan="${roles.size() + 1}">${g.key}</td></tr>
    <c:forEach items="${g.value}" var="p"><tr><td>${p.label}</td>
      <c:forEach items="${roles}" var="r"><td class="tick"><input type="checkbox" data-role="${r.id}" data-perm="${p}" aria-label="${p.label} for <c:out value='${r.label}'/>" ${r.permissions.contains(p) ? 'checked' : ''}></td></c:forEach></tr>
    </c:forEach>
  </c:forEach>
  </tbody>
</table>
</section>
</t:layout>
