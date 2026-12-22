<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="员工账号"/>
<c:set var="pageHeading" value="${empty formUser.id ? '新建员工账号' : '编辑员工账号'}"/>
<c:set var="activeMenu" value="users"/>
<%@ include file="../common/header.jspf" %>

<div class="card">
    <div class="card-head">
        <h3>账号信息</h3>
        <a class="btn btn-sm" href="${ctx}/users">返回列表</a>
    </div>
    <div class="card-body">
        <c:if test="${not empty error}">
            <div class="alert alert-error"><span>✖</span><span>${fn:escapeXml(error)}</span></div>
        </c:if>
        <div class="alert alert-info">
            <span>i</span>
            <span>医生账号请在「医生管理」中新增（会同时建立执业档案）；患者账号由注册页产生。</span>
        </div>
        <form method="post" action="${ctx}/users/save" id="userForm">
            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
            <input type="hidden" name="id" value="${formUser.id}">
            <div class="form-grid">
                <div class="field">
                    <label>用户名 <span class="req">*</span></label>
                    <input type="text" name="username" id="username" required maxlength="20"
                           value="${fn:escapeXml(formUser.username)}" placeholder="4~20 位字母或数字">
                </div>
                <div class="field">
                    <label>姓名 <span class="req">*</span></label>
                    <input type="text" name="realName" required maxlength="20"
                           value="${fn:escapeXml(formUser.realName)}">
                </div>
                <div class="field">
                    <label>角色 <span class="req">*</span></label>
                    <select name="role" required>
                        <c:forEach var="entry" items="${roleNames}">
                            <c:if test="${entry.key ne 'DOCTOR' and entry.key ne 'PATIENT'}">
                                <option value="${entry.key}" ${formUser.role eq entry.key ? 'selected' : ''}>${entry.value}</option>
                            </c:if>
                        </c:forEach>
                    </select>
                </div>
                <div class="field">
                    <label>所属科室</label>
                    <select name="deptId">
                        <option value="">不指定</option>
                        <c:forEach var="dept" items="${departments}">
                            <option value="${dept.id}" ${formUser.deptId eq dept.id ? 'selected' : ''}>${fn:escapeXml(dept.name)}</option>
                        </c:forEach>
                    </select>
                </div>
                <div class="field">
                    <label>手机号</label>
                    <input type="tel" name="phone" maxlength="11"
                           value="${fn:escapeXml(formUser.phone)}">
                </div>
                <div class="field">
                    <label>电子邮箱</label>
                    <input type="email" name="email" maxlength="100"
                           value="${fn:escapeXml(formUser.email)}">
                </div>
                <div class="field">
                    <label>${empty formUser.id ? '初始密码' : '重置密码（留空表示不修改）'}</label>
                    <input type="password" name="password" minlength="6" maxlength="32"
                           ${empty formUser.id ? 'required' : ''} placeholder="6~32 位">
                </div>
                <div class="field">
                    <label>状态</label>
                    <select name="status">
                        <option value="1" ${formUser.status == 1 ? 'selected' : ''}>正常</option>
                        <option value="0" ${formUser.status == 0 ? 'selected' : ''}>禁用</option>
                    </select>
                </div>
            </div>
            <div class="form-actions">
                <button type="submit" class="btn btn-primary">保存</button>
                <a class="btn" href="${ctx}/users">取消</a>
            </div>
        </form>
    </div>
</div>

<%@ include file="../common/footer.jspf" %>
