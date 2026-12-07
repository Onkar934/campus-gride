<%@ page contentType="text/html;charset=UTF-8" trimDirectiveWhitespaces="true" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="status" value="${pageContext.errorData.statusCode}"/>
<!doctype html>
<html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>Problem - CampusGrid</title><link rel="stylesheet" href="${ctx}/css/app.css"></head>
<body><div class="empty" style="padding-top:18vh">
  <h1>${status == 403 ? 'You do not have access to this' : status == 404 ? 'Page not found' : 'Something went wrong'}</h1>
  <p>${status == 403 ? 'Your role does not include the permission it needs. An administrator can change that.' : status == 404 ? 'The address may be mistyped.' : 'Try again. If it keeps happening, tell an administrator.'}</p>
  <a class="btn" href="${ctx}/">Go to the dashboard</a>
</div></body></html>
