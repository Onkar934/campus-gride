<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="items" required="true" type="java.util.List" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Hands the period list to JavaScript without inline scripts. --%>
<ul id="periods" hidden><c:forEach items="${items}" var="p"><li data-label="<c:out value='${p.label}'/>" data-start="${p.startTime}" data-end="${p.endTime}" data-brk="<c:out value='${p.breakAfter}'/>"></li></c:forEach></ul>
