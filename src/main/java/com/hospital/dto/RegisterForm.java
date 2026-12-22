package com.hospital.dto;

import java.io.Serializable;

/**
 * 患者自助注册表单，避免 Service 方法出现一长串字符串参数。
 *
 * <p>同时作为表单回显对象：校验失败时 Controller 把它放回 request，
 * JSP 用 {@code ${form.name}} 重新填回输入框，用户不需要重填。
 */
public class RegisterForm implements Serializable {

    private static final long serialVersionUID = 1L;

    private String username;
    private String password;
    private String confirmPassword;
    private String name;
    private String gender;
    private String phone;
    private String email;
    private String idCard;
    private String birthDate;
    private String address;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getIdCard() {
        return idCard;
    }

    public void setIdCard(String idCard) {
        this.idCard = idCard;
    }

    public String getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(String birthDate) {
        this.birthDate = birthDate;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }
}
