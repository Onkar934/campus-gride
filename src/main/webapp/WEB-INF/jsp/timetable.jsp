<%@ page contentType="text/html;charset=UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="sec" uri="http://www.springframework.org/security/tags" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Timetable" active="timetable" script="timetable">
<jsp:attribute name="actions">
  <sec:authorize access="hasAuthority('REPORT_EXPORT')"><a class="btn soft" id="csv" href="#">Export CSV</a></sec:authorize>
  <button class="btn" type="button" onclick="print()">Print</button>
</jsp:attribute>
<jsp:body>
<t:periods items="${periods}"/>
<sec:authorize access="hasAuthority('TIMETABLE_EDIT')" var="canEdit"/>
<div id="cfg" hidden data-edit="${canEdit}" data-dept="${me.departmentId}" data-section="${me.sectionId}" data-faculty="${me.facultyId}" data-days="${daysCsv}"></div>
<div class="bar">
  <div class="seg" id="views">
    <c:if test="${not empty sections}"><button type="button" data-view="section">Section</button></c:if>
    <c:if test="${not empty faculty}"><button type="button" data-view="faculty">Faculty</button></c:if>
    <c:if test="${not empty rooms}"><button type="button" data-view="room">Room</button></c:if>
  </div>
  <label id="l-section" hidden>Section<select><c:forEach items="${sections}" var="o"><option value="${o.id()}" data-program="<c:out value='${o.program()}'/>" data-sem="${o.semester()}" data-div="<c:out value='${o.division()}'/>"><c:out value="${o.label()}"/></option></c:forEach></select></label>
  <label id="l-faculty" hidden>Faculty<select><c:forEach items="${faculty}" var="o"><option value="${o.id()}"><c:out value="${o.label()}"/></option></c:forEach></select></label>
  <label id="l-room" hidden>Room<select><c:forEach items="${rooms}" var="o"><option value="${o.id()}"><c:out value="${o.label()}"/></option></c:forEach></select></label>
  <label>Version<select id="tt"><c:forEach items="${timetables}" var="x"><option value="${x.id}" data-status="${x.status}" ${x.status == 'PUBLISHED' ? 'selected' : ''}><c:out value="${x.name}"/> (${x.status.name().toLowerCase()})</option></c:forEach></select></label>
</div>
<section class="card scroll"><div id="grid"></div></section>
<c:if test="${canEdit}"><p class="editing-hint">Drag a class to a green slot to move it, or select it to choose the slot and room. Moves that would clash are refused.</p></c:if>
<dialog id="dlg"></dialog>
</jsp:body>
</t:layout>
