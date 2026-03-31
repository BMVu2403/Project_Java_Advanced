package com.restaurant.service;

import com.restaurant.dao.UserDAO;
import com.restaurant.model.Role;
import com.restaurant.model.User;
import com.restaurant.util.PasswordHasher;

import java.sql.SQLException;
import java.util.List;

/**
 * Quản lý người dùng (manager): tạo đầu bếp, vô hiệu hóa tài khoản với rule an
 * toàn.
 */
public class UserAdminService {

    private final UserDAO userDAO = new UserDAO();
    private final AuthService authService = new AuthService();

    public List<User> listUsers() throws ServiceException {
        try {
            return userDAO.listAllForAdmin();
        } catch (SQLException e) {
            throw new ServiceException("Khong tai duoc danh sach nguoi dung.", e);
        }
    }

    public long createChef(String username, String password, String confirmPassword) throws ServiceException {
        authService.validateUsernameForNewAccount(username);
        authService.validatePasswordForNewAccount(password);
        if (!password.equals(confirmPassword)) {
            throw new ServiceException("Mat khau xac nhan khong khop.");
        }
        try {
            String u = username.trim();
            if (userDAO.existsByUsername(u)) {
                throw new ServiceException("Ten dang nhap da ton tai.");
            }
            String hash = PasswordHasher.hash(password);
            return userDAO.insertChef(u, hash);
        } catch (SQLException e) {
            throw new ServiceException("Loi CSDL khi tao tai khoan dau bep.", e);
        }
    }

    /**
     * Vô hiệu hóa user theo id.
     *
     * @param actingManagerId manager đang thao tác (không cho tự vô hiệu chính
     *                        mình)
     * 
     *                        
     */
    public void deactivateUser(long actingManagerId, long targetUserId) throws ServiceException {
        if (targetUserId == actingManagerId) {
            throw new ServiceException("Khong the vo hieu hoa chinh tai khoan dang dang nhap.");
        }
        try {
            User target = userDAO.findById(targetUserId)
                    .orElseThrow(() -> new ServiceException("Khong tim thay nguoi dung co id = " + targetUserId + "."));
            if (!target.isActive()) {
                throw new ServiceException("Tai khoan nay da bi vo hieu hoa truoc do.");
            }
            if (target.getRole() == Role.MANAGER) {
                int activeManagers = userDAO.countActiveByRole(Role.MANAGER);
                if (activeManagers <= 1) {
                    throw new ServiceException("Khong the vo hieu hoa manager cuoi cung dang hoat dong.");
                }
            }
            int n = userDAO.setActive(targetUserId, false);
            if (n != 1) {
                throw new ServiceException("Khong cap nhat duoc trang thai tai khoan.");
            }
        } catch (SQLException e) {
            throw new ServiceException("Loi CSDL khi vo hieu hoa.", e);
        }
    }
}