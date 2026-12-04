<%@ page contentType="text/html;charset=UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Sign in - CampusGrid</title>
  <link rel="stylesheet" href="${ctx}/css/app.css">
</head>
<body>
<div class="login">
  <aside class="intro">
    <span class="brand"><span class="mark"><t:icon n="timetable"/></span>CampusGrid</span>
    <div>
      <h2>Timetables, rooms and teachers, planned together.</h2>
      <ul>
        <li><t:icon n="generate"/>Clash-free timetables generated in seconds</li>
        <li><t:icon n="floorplan"/>Live floor plan with free-room finder</li>
        <li><t:icon n="roles"/>Each role sees only what it needs</li>
      </ul>
    </div>
    <small>University timetable and room planning</small>
  </aside>
  <section>
    <div>
      <h1>Sign in</h1>
      <p class="muted">Use your university account.</p>
    </div>
    <c:if test="${param.error != null}"><div class="note bad" role="alert">Wrong username or password. After five wrong tries the account is locked for five minutes.</div></c:if>
    <c:if test="${param.logout != null}"><div class="note good">You are signed out.</div></c:if>
    <form method="post" action="${ctx}/login">
      <input type="hidden" name="_csrf" value="${_csrf.token}">
      <label>Username<input name="username" autocomplete="username" required autofocus></label>
      <label>Password<input name="password" type="password" autocomplete="current-password" required></label>
      <button class="btn">Sign in</button>
    </form>
    <p class="muted small">Forgot your password? Ask the administrator to reset it.</p>
  </section>
</div>
</body>
</html>
