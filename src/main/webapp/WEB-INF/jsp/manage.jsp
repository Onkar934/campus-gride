<%@ page contentType="text/html;charset=UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="sec" uri="http://www.springframework.org/security/tags" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<t:layout title="Academic data" active="manage" script="manage">
<jsp:attribute name="actions"><button class="btn" id="new" type="button">Add</button></jsp:attribute>
<jsp:body>
<div id="cfg" hidden data-type="${type}"></div>
<select id="roomTypes" hidden><c:forEach items="${types}" var="x"><option value="${x}" data-teaching="${x.teaching}">${x.label}</option></c:forEach></select>
<div class="bar"><div class="seg" id="tabs"></div></div>
<section class="card scroll"><div id="list"></div></section>
<dialog id="dlg"></dialog>
</jsp:body>
</t:layout>
