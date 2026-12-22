<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageTitle" value="个人中心"/>
<c:set var="pageHeading" value="个人中心"/>
<c:set var="activeMenu" value="profile"/>
<%@ include file="common/header.jspf" %>

<div class="form-grid" style="grid-template-columns:1fr 1fr;align-items:start;">
    <div class="card">
        <div class="card-head"><h3>基本资料</h3><span class="tag">${profileUser.roleName}</span></div>
        <div class="card-body">
            <c:if test="${not empty error}">
                <div class="alert alert-error"><span>✖</span><span>${fn:escapeXml(error)}</span></div>
            </c:if>
            <form method="post" action="${ctx}/profile/save">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                <div class="field" style="margin-bottom:12px;">
                    <label>登录名</label>
                    <input type="text" value="${fn:escapeXml(profileUser.username)}" readonly>
                </div>
                <div class="field" style="margin-bottom:12px;">
                    <label>姓名</label>
                    <input type="text" name="realName" required maxlength="20"
                           value="${fn:escapeXml(profileUser.realName)}">
                </div>
                <div class="field" style="margin-bottom:12px;">
                    <label>手机号</label>
                    <input type="tel" name="phone" maxlength="11" value="${fn:escapeXml(profileUser.phone)}">
                    <span class="help">可用于找回密码，同时也是患者档案的联系电话</span>
                </div>
                <div class="field" style="margin-bottom:12px;">
                    <label>电子邮箱</label>
                    <input type="email" name="email" maxlength="100" value="${fn:escapeXml(profileUser.email)}">
                    <span class="help">填写后可在忘记密码时通过「邮箱验证」找回</span>
                </div>
                <div class="field" style="margin-bottom:12px;">
                    <label>密保问题</label>
                    <select name="securityQuestion">
                        <option value="">不设置 / 保持原密保问题</option>
                        <option value="您的出生地是？" ${profileUser.securityQuestion eq '您的出生地是？' ? 'selected' : ''}>您的出生地是？</option>
                        <option value="您母亲的姓名是？" ${profileUser.securityQuestion eq '您母亲的姓名是？' ? 'selected' : ''}>您母亲的姓名是？</option>
                        <option value="您就读的第一所小学是？" ${profileUser.securityQuestion eq '您就读的第一所小学是？' ? 'selected' : ''}>您就读的第一所小学是？</option>
                        <option value="您最喜欢的食物是？" ${profileUser.securityQuestion eq '您最喜欢的食物是？' ? 'selected' : ''}>您最喜欢的食物是？</option>
                    </select>
                    <span class="help">
                        <c:choose>
                            <c:when test="${profileUser.securitySet}">已设置密保问题：${fn:escapeXml(profileUser.securityQuestion)}（答案以哈希保存）</c:when>
                            <c:otherwise>尚未设置密保问题，设置后可通过密保问题找回密码</c:otherwise>
                        </c:choose>
                    </span>
                </div>
                <div class="field" style="margin-bottom:12px;">
                    <label>密保答案</label>
                    <input type="text" name="securityAnswer" maxlength="50" autocomplete="off"
                           placeholder="留空表示不修改密保设置">
                    <span class="help">修改密保问题需同时填写新答案；答案不会以明文保存</span>
                </div>
                <div class="detail-grid" style="margin-bottom:12px;">
                    <div class="detail-item"><div class="k">所属科室</div>
                        <div class="v">${empty profileUser.deptName ? '-' : fn:escapeXml(profileUser.deptName)}</div></div>
                    <div class="detail-item"><div class="k">最近登录</div>
                        <div class="v">
                            <c:choose>
                                <c:when test="${empty profileUser.lastLogin}">-</c:when>
                                <c:otherwise><fmt:formatDate value="${profileUser.lastLogin}" pattern="yyyy-MM-dd HH:mm"/></c:otherwise>
                            </c:choose>
                        </div></div>
                </div>
                <button type="submit" class="btn btn-primary">保存资料</button>
            </form>
        </div>
    </div>

    <div class="card">
        <div class="card-head"><h3>修改密码</h3></div>
        <div class="card-body">
            <c:if test="${not empty pwdError}">
                <div class="alert alert-error"><span>✖</span><span>${fn:escapeXml(pwdError)}</span></div>
            </c:if>
            <div class="alert alert-info">
                <span>i</span><span>密码以 PBKDF2 加盐哈希存储，系统无法查看原密码，只能重置。</span>
            </div>
            <form method="post" action="${ctx}/profile/password">
                <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
                <div class="field" style="margin-bottom:12px;">
                    <label>原密码</label>
                    <input type="password" name="oldPassword" required maxlength="32">
                </div>
                <div class="field" style="margin-bottom:12px;">
                    <label>新密码</label>
                    <input type="password" name="newPassword" required minlength="6" maxlength="32">
                </div>
                <div class="field" style="margin-bottom:12px;">
                    <label>确认新密码</label>
                    <input type="password" name="confirmPassword" required minlength="6" maxlength="32">
                </div>
                <button type="submit" class="btn btn-primary">修改密码</button>
            </form>
        </div>
    </div>
</div>

<%@ include file="common/footer.jspf" %>
