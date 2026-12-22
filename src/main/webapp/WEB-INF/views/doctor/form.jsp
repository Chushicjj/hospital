<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="医生管理"/>
<c:set var="pageHeading" value="${empty formDoctor.id ? '新增医生' : '编辑医生'}"/>
<c:set var="activeMenu" value="doctors"/>
<%@ include file="../common/header.jspf" %>

<div class="card">
    <div class="card-head">
        <h3>医生信息</h3>
        <a class="btn btn-sm" href="${ctx}/doctors">返回列表</a>
    </div>
    <div class="card-body">
        <c:if test="${not empty error}">
            <div class="alert alert-error"><span>✖</span><span>${fn:escapeXml(error)}</span></div>
        </c:if>
        <c:if test="${empty formDoctor.id}">
            <div class="alert alert-info">
                <span>i</span><span>保存时会同时创建登录账号与医生执业档案，成功后医生即可用该账号登录。</span>
            </div>
        </c:if>
        <form method="post" action="${ctx}/doctors/save">
            <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
            <input type="hidden" name="id" value="${formDoctor.id}">
            <div class="form-grid">
                <div class="field">
                    <label>姓名 <span class="req">*</span></label>
                    <input type="text" name="realName" required maxlength="20"
                           value="${fn:escapeXml(formDoctor.realName)}">
                </div>
                <div class="field">
                    <label>手机号</label>
                    <input type="tel" name="phone" maxlength="11" value="${fn:escapeXml(formDoctor.phone)}">
                </div>
                <c:if test="${empty formDoctor.id}">
                    <div class="field">
                        <label>登录名 <span class="req">*</span></label>
                        <input type="text" name="username" required maxlength="20"
                               value="${fn:escapeXml(formDoctor.username)}" placeholder="4~20 位字母或数字">
                    </div>
                    <div class="field">
                        <label>初始密码 <span class="req">*</span></label>
                        <input type="password" name="password" required minlength="6" maxlength="32">
                    </div>
                </c:if>
                <c:if test="${not empty formDoctor.id}">
                    <div class="field">
                        <label>登录名</label>
                        <input type="text" value="${fn:escapeXml(formDoctor.username)}" readonly>
                        <span class="help">登录名创建后不可修改</span>
                    </div>
                </c:if>
                <div class="field">
                    <label>所属科室 <span class="req">*</span></label>
                    <select name="deptId" required>
                        <option value="">请选择</option>
                        <c:forEach var="dept" items="${departments}">
                            <option value="${dept.id}" ${formDoctor.deptId eq dept.id ? 'selected' : ''}>${fn:escapeXml(dept.name)}</option>
                        </c:forEach>
                    </select>
                </div>
                <div class="field">
                    <label>职称 <span class="req">*</span></label>
                    <select name="title" required>
                        <c:forTokens var="t" items="主任医师,副主任医师,主治医师,住院医师" delims=",">
                            <option value="${t}" ${formDoctor.title eq t ? 'selected' : ''}>${t}</option>
                        </c:forTokens>
                    </select>
                </div>
                <div class="field">
                    <label>挂号费（元） <span class="req">*</span></label>
                    <input type="number" name="regFee" step="0.01" min="0" max="1000" required
                           value="${formDoctor.regFee}">
                </div>
                <div class="field">
                    <label>出诊状态</label>
                    <select name="status">
                        <option value="1" ${formDoctor.status == 1 ? 'selected' : ''}>在岗</option>
                        <option value="0" ${formDoctor.status == 0 ? 'selected' : ''}>停诊</option>
                    </select>
                </div>
                <div class="field full">
                    <label>擅长领域</label>
                    <input type="text" name="specialty" maxlength="100"
                           value="${fn:escapeXml(formDoctor.specialty)}">
                </div>
                <div class="field full">
                    <label>个人简介</label>
                    <textarea name="intro" maxlength="500">${fn:escapeXml(formDoctor.intro)}</textarea>
                </div>
            </div>
            <div class="form-actions">
                <button type="submit" class="btn btn-primary">保存</button>
                <a class="btn" href="${ctx}/doctors">取消</a>
            </div>
        </form>
    </div>
</div>

<%@ include file="../common/footer.jspf" %>
