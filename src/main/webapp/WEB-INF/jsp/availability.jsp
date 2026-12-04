<%@ page contentType="text/html;charset=UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="sec" uri="http://www.springframework.org/security/tags" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Availability" active="availability" script="availability" sub="Blocked periods are never used by the generator.">
<t:periods items="${periods}"/>
<div id="cfg" hidden data-days="${daysCsv}"></div>
<c:choose>
<c:when test="${empty faculty}"><p class="card">Your account is not linked to a faculty member.</p></c:when>
<c:otherwise>
<div class="bar">
  <label>Faculty<select id="fac"><c:forEach items="${faculty}" var="o"><option value="${o.id()}"><c:out value="${o.label()}"/></option></c:forEach></select></label>
  <button class="btn" id="save" type="button">Save availability</button>
</div>
<section class="card scroll"><div id="grid"></div></section>
</c:otherwise>
</c:choose>
</t:layout>
