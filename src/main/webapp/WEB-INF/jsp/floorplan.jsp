<%@ page contentType="text/html;charset=UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="sec" uri="http://www.springframework.org/security/tags" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Floor plan" active="floorplan" script="floorplan">
<jsp:attribute name="actions">
  <sec:authorize access="hasAuthority('FLOORPLAN_EDIT')">
    <button class="btn soft" id="add" type="button" hidden>Add room</button>
    <button class="btn go" id="save" type="button" hidden>Save layout</button>
    <button class="btn" id="edit" type="button">Edit layout</button>
  </sec:authorize>
</jsp:attribute>
<jsp:body>
<t:periods items="${periods}"/>
<div id="cfg" hidden data-day="${now.day()}" data-period="${now.period()}" data-live="${now.live()}" data-days="${daysCsv}"></div>
<div class="bar">
  <div class="seg" id="days" role="group" aria-label="Day"></div>
  <div class="seg" id="slots" role="group" aria-label="Period"></div>
  <button class="btn soft" id="now" type="button">Now</button>
  <label>Version<select id="tt"><c:forEach items="${timetables}" var="x"><option value="${x.id}" ${x.status == 'PUBLISHED' ? 'selected' : ''}><c:out value="${x.name}"/> (${x.status.name().toLowerCase()})</option></c:forEach></select></label>
</div>
<div class="plan">
  <div class="lift card" id="lift">
    <c:set var="b" value=""/>
    <c:forEach items="${floors}" var="f">
      <c:if test="${f.building() != b}"><h3><c:out value="${f.building()}"/></h3><c:set var="b" value="${f.building()}"/></c:if>
      <button type="button" data-floor="${f.id()}"><c:out value="${f.name()}"/></button>
    </c:forEach>
  </div>
  <div class="card canvas">
    <svg id="svg" viewBox="0 0 1000 560" role="group" aria-label="Floor plan"></svg>
    <div class="legend">
      <span><i style="background:#c9f2df"></i>Free</span>
      <span><i style="background:linear-gradient(90deg,#ffd9e4,#d9e9ff,#e6deff)"></i>In use, coloured by course</span>
      <span><i style="background:#ececf4"></i>Not a classroom</span>
    </div>
  </div>
  <aside>
    <section class="card" id="detail"><h2>Room details</h2><p class="muted">Select a room on the plan.</p></section>
    <section class="card" style="margin-top:18px">
      <h2>Find a free room</h2>
      <form id="find" style="display:grid;gap:10px">
        <label>Seats needed<input type="number" name="capacity" min="0" value="40"></label>
        <label>Type<select name="type"><option value="">Any</option><c:forEach items="${types}" var="x"><c:if test="${x.teaching}"><option value="${x}">${x.label}</option></c:if></c:forEach></select></label>
        <button class="btn soft">Find</button>
      </form>
      <div id="found" class="slots"></div>
    </section>
  </aside>
</div>
<dialog id="dlg"><form id="roomForm"><h2>Add room</h2>
  <label>Code<input name="code" maxlength="20" required></label>
  <label>Name<input name="name" maxlength="60"></label>
  <label>Type<select name="type"><c:forEach items="${types}" var="x"><option value="${x}">${x.label}</option></c:forEach></select></label>
  <label>Capacity<input name="capacity" type="number" min="0" value="60"></label>
  <div class="row"><button class="btn soft" type="button" data-close>Cancel</button><button class="btn">Add room</button></div>
</form></dialog>
</jsp:body>
</t:layout>
