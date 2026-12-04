<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="title" required="true" %>
<%@ attribute name="active" required="true" %>
<%@ attribute name="sub" %>
<%@ attribute name="script" %>
<%@ attribute name="actions" fragment="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="sec" uri="http://www.springframework.org/security/tags" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <meta name="ctx" content="${ctx}">
  <meta name="csrf" content="${_csrf.token}">
  <title><c:out value="${title}"/> - CampusGrid</title>
  <link rel="stylesheet" href="${ctx}/css/app.css">
</head>
<body>
<div class="shell">
  <aside class="side" id="side">
    <a class="brand" href="${ctx}/"><span class="mark"><t:icon n="timetable"/></span>CampusGrid</a>
    <button class="menu" type="button" onclick="document.getElementById('side').classList.toggle('open')">Menu</button>
    <nav>
      <a class="${active == 'dashboard' ? 'on' : ''}" href="${ctx}/"><t:icon n="dashboard"/>Dashboard</a>
      <sec:authorize access="hasAnyAuthority('TIMETABLE_VIEW_OWN','TIMETABLE_VIEW_ALL')"><a class="${active == 'timetable' ? 'on' : ''}" href="${ctx}/timetable"><t:icon n="timetable"/>Timetable</a></sec:authorize>
      <sec:authorize access="hasAuthority('FLOORPLAN_VIEW')"><a class="${active == 'floorplan' ? 'on' : ''}" href="${ctx}/floorplan"><t:icon n="floorplan"/>Floor plan</a></sec:authorize>
      <sec:authorize access="hasAnyAuthority('TIMETABLE_GENERATE','TIMETABLE_PUBLISH')"><a class="${active == 'generate' ? 'on' : ''}" href="${ctx}/generate"><t:icon n="generate"/>Generate</a></sec:authorize>
      <sec:authorize access="hasAnyAuthority('AVAILABILITY_EDIT_OWN','MASTER_MANAGE')"><a class="${active == 'availability' ? 'on' : ''}" href="${ctx}/availability"><t:icon n="availability"/>Availability</a></sec:authorize>
      <sec:authorize access="hasAuthority('MASTER_MANAGE')"><a class="${active == 'manage' ? 'on' : ''}" href="${ctx}/manage/departments"><t:icon n="manage"/>Academic data</a></sec:authorize>
      <sec:authorize access="hasAnyAuthority('USER_MANAGE','ROLE_MANAGE','AUDIT_VIEW')"><b>Administration</b></sec:authorize>
      <sec:authorize access="hasAuthority('USER_MANAGE')"><a class="${active == 'users' ? 'on' : ''}" href="${ctx}/users"><t:icon n="users"/>Users</a></sec:authorize>
      <sec:authorize access="hasAuthority('ROLE_MANAGE')"><a class="${active == 'roles' ? 'on' : ''}" href="${ctx}/roles"><t:icon n="roles"/>Roles and permissions</a></sec:authorize>
      <sec:authorize access="hasAuthority('AUDIT_VIEW')"><a class="${active == 'audit' ? 'on' : ''}" href="${ctx}/audit"><t:icon n="audit"/>Audit log</a></sec:authorize>
    </nav>
    <div class="who">
      <sec:authentication property="principal.fullName"/><br>
      <span class="chip" style="--c:<sec:authentication property="principal.roleColor"/>"><sec:authentication property="principal.roleLabel"/></span><br>
      <a href="${ctx}/profile">Profile</a>
      <form method="post" action="${ctx}/logout"><input type="hidden" name="_csrf" value="${_csrf.token}"><button class="linkish">Sign out</button></form>
    </div>
  </aside>
  <main>
    <div class="head">
      <div><h1><c:out value="${title}"/></h1><c:if test="${not empty sub}"><p><c:out value="${sub}"/></p></c:if></div>
      <div class="row"><c:if test="${not empty actions}"><jsp:invoke fragment="actions"/></c:if></div>
    </div>
    <jsp:doBody/>
  </main>
</div>
<div id="toast" role="status" aria-live="polite"></div>
<script src="${ctx}/js/app.js"></script>
<c:if test="${not empty script}"><script src="${ctx}/js/${script}.js"></script></c:if>
</body>
</html>
