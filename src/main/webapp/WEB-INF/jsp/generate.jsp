<%@ page contentType="text/html;charset=UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="sec" uri="http://www.springframework.org/security/tags" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Generate timetable" active="generate" script="generate" sub="Drafts stay private until you publish one.">
<sec:authorize access="hasAuthority('TIMETABLE_GENERATE')" var="canGen"/>
<sec:authorize access="hasAuthority('TIMETABLE_PUBLISH')" var="canPub"/>
<c:if test="${canGen}">
<section class="card" style="margin-bottom:20px">
  <form id="gen" class="bar" style="margin:0">
    <label style="flex:1">Draft name<input name="name" maxlength="80" required placeholder="Even Semester 2027"></label>
    <button class="btn go">Generate draft</button>
  </form>
  <p class="muted" style="margin:12px 0 0">No section, teacher or room is ever double-booked. Room type, capacity, teacher availability, daily limits and breaks are respected. Gaps and uneven days are then reduced.</p>
</section>
</c:if>
<div id="report"></div>
<section class="card scroll">
  <h2>Versions</h2>
  <c:if test="${empty timetables}"><p class="empty">No timetable yet. Generate the first draft above.</p></c:if>
  <c:if test="${not empty timetables}">
  <table class="list">
    <thead><tr><th>Name</th><th>Status</th><th>Placed</th><th>Quality</th><th>Time taken</th><th>Created</th><th></th></tr></thead>
    <tbody><c:forEach items="${timetables}" var="x">
      <tr><td><strong><c:out value="${x.name}"/></strong></td><td><span class="chip ${x.status}">${x.status.name().charAt(0)}${x.status.name().substring(1).toLowerCase()}</span></td>
        <td class="num">${x.placed} / ${x.total}</td><td class="num">${x.quality}</td><td class="num">${x.tookMs / 1000.0} s</td>
        <td>${x.createdAt.format(fmt)} by <c:out value="${x.createdBy}"/></td>
        <td class="act">
          <a class="btn soft sm" href="${pageContext.request.contextPath}/timetable?tt=${x.id}">Open</a>
          <c:if test="${x.status != 'PUBLISHED'}">
            <c:if test="${canPub}"><button class="btn go sm" data-publish="${x.id}">Publish</button></c:if>
            <c:if test="${canGen}"><button class="btn danger sm" data-delete="${x.id}">Delete</button></c:if>
          </c:if>
        </td></tr></c:forEach></tbody>
  </table></c:if>
</section>
</t:layout>
