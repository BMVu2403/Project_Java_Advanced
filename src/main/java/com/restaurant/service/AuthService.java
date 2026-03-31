package com.restaurant.service;

import com.restaurant.dao.UserDAO;
import com.restaurant.model.User;
import com.restaurant.util.PasswordHasher;

import java.sql.SQLException;

public class AuthService {

    private static final int USERNAME_MIN = 3;
    private static final int USERNAME_MAX = 100;
    private static final int PASSWORD_MIN = 6;
    private static final int PASSWORD_MAX = 128;

    private final UserDAO userDAO = new UserDAO();

    public User login(String username, String password) throws ServiceException {
        if (isBlank(username) || isBlank(password)) {
            throw new ServiceException("Ten dang nhap va mat khau khong duoc de trong.");
        }
        try {
            User u = userDAO.findByUsername(username.trim()).orElse(null);
            if (u == null || !PasswordHasher.verify(password, u.getPasswordHash())) {
                throw new ServiceException("Sai ten dang nhap hoac mat khau.");
            }
            if (!u.isActive()) {
                throw new ServiceException("Tai khoan da bi vo hieu hoa.");
            }
            return u;
        } catch (SQLException e) {
            throw new ServiceException("Loi co so du lieu khi dang nhap.", e);
        }
    }

    public void registerCustomer(String username, String password, String confirmPassword) throws ServiceException {
        validateUsername(username);
        validatePassword(password);
        if (!password.equals(confirmPassword)) {
            throw new ServiceException("Mat khau xac nhan khong khop.");
        }
        try {
            if (userDAO.existsByUsername(username.trim())) {
                throw new ServiceException("Ten dang nhap da ton tai.");
            }
            String hash = PasswordHasher.hash(password);
            userDAO.insertCustomer(username.trim(), hash);
        } catch (SQLException e) {
            throw new ServiceException("Loi co so du lieu khi dang ky.", e);
        }
    }

    /** Dùng khi tạo tài khoản mới (đăng ký khách / tạo đầu bếp). */
    public void validateUsernameForNewAccount(String username) throws ServiceException {
        validateUsername(username);
    }

    public void validatePasswordForNewAccount(String password) throws ServiceException {
        validatePassword(password);
    }

    private void validateUsername(String username) throws ServiceException {
        if (username == null || username.isBlank()) {
            throw new ServiceException("Ten dang nhap khong duoc de trong.");
        }
        String u = username.trim();
        if (u.length() < USERNAME_MIN || u.length() > USERNAME_MAX) {
            throw new ServiceException("Ten dang nhap phai tu " + USERNAME_MIN + " den " + USERNAME_MAX + " ky tu.");
        }
        if (!u.matches("[a-zA-Z0-9_]+")) {
            throw new ServiceException("Ten dang nhap chi gom chu, so va dau gach duoi.");
        }
    }

    private void validatePassword(String password) throws ServiceException {
        if (password == null || password.isBlank()) {
            throw new ServiceException("Mat khau khong duoc de trong.");
        }
        if (password.length() < PASSWORD_MIN || password.length() > PASSWORD_MAX) {
            throw new ServiceException("Mat khau phai tu " + PASSWORD_MIN + " den " + PASSWORD_MAX + " ky tu.");
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}