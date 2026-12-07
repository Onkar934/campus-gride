<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="title" required="true" %>
<%@ attribute name="active" required="true" %>
<%@ attribute name="sub" %>
<%@ attribute name="script" %>
<%@ attribute name="actions" fragment="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <meta name="ctx" content="${ctx}">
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
      <c:if test="${perm.TIMETABLE_VIEW_OWN || perm.TIMETABLE_VIEW_ALL}"><a class="${active == 'timetable' ? 'on' : ''}" href="${ctx}/timetable"><t:icon n="timetable"/>Timetable</a></c:if>
      <c:if test="${perm.FLOORPLAN_VIEW}"><a class="${active == 'floorplan' ? 'on' : ''}" href="${ctx}/floorplan"><t:icon n="floorplan"/>Floor plan</a></c:if>
      <c:if test="${perm.TIMETABLE_GENERATE || perm.TIMETABLE_PUBLISH}"><a class="${active == 'generate' ? 'on' : ''}" href="${ctx}/generate"><t:icon n="generate"/>Generate</a></c:if>
      <c:if test="${perm.AVAILABILITY_EDIT_OWN || perm.MASTER_MANAGE}"><a class="${active == 'availability' ? 'on' : ''}" href="${ctx}/availability"><t:icon n="availability"/>Availability</a></c:if>
      <c:if test="${perm.MASTER_MANAGE}"><a class="${active == 'manage' ? 'on' : ''}" href="${ctx}/manage/departments"><t:icon n="manage"/>Academic data</a></c:if>
      <c:if test="${perm.USER_MANAGE || perm.ROLE_MANAGE || perm.AUDIT_VIEW}"><b>Administration</b></c:if>
      <c:if test="${perm.USER_MANAGE}"><a class="${active == 'users' ? 'on' : ''}" href="${ctx}/users"><t:icon n="users"/>Users</a></c:if>
      <c:if test="${perm.ROLE_MANAGE}"><a class="${active == 'roles' ? 'on' : ''}" href="${ctx}/roles"><t:icon n="roles"/>Roles and permissions</a></c:if>
      <c:if test="${perm.AUDIT_VIEW}"><a class="${active == 'audit' ? 'on' : ''}" href="${ctx}/audit"><t:icon n="audit"/>Audit log</a></c:if>
    </nav>
    <div class="who">
      <c:out value="${me.fullName}"/><br>
      <span class="chip" style="--c:${me.roleColor}"><c:out value="${me.roleLabel}"/></span><br>
      <a href="${ctx}/profile">Profile</a>
      <form method="post" action="${ctx}/logout"><button class="linkish">Sign out</button></form>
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
