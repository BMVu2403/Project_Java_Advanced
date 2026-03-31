package com.restaurant.service;

import com.restaurant.dao.OrderDAO;
import com.restaurant.dao.ReviewDAO;
import com.restaurant.model.ReviewListRow;
import com.restaurant.util.DBConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class ReviewService {

    private static final int RATING_MIN = 1;
    private static final int RATING_MAX = 5;

    private final ReviewDAO reviewDAO = new ReviewDAO();
    private final OrderDAO orderDAO = new OrderDAO();

    public List<OrderDAO.PaidOrderSummary> listPaidOrdersForCustomer(long customerUserId) throws ServiceException {
        try {
            return orderDAO.listPaidOrdersForCustomer(customerUserId);
        } catch (SQLException e) {
            throw new ServiceException("Khong tai duoc lich su order da thanh toan.", e);
        }
    }

    public List<ReviewListRow> listAllReviewsForManager() throws ServiceException {
        try {
            return reviewDAO.listAllForManager();
        } catch (SQLException e) {
            throw new ServiceException("Khong tai duoc danh sach danh gia.", e);
        }
    }

    public void submitOrderLevelReview(long customerUserId, long orderId, int rating, String comment)
            throws ServiceException {
        validateRating(rating);
        String c = normalizeComment(comment);
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (reviewDAO.findPaidOrderIdForCustomer(conn, customerUserId, orderId).isEmpty()) {
                    throw new ServiceException(
                            "Chi duoc danh gia order da thanh toan (PAID) va thuoc tai khoan cua ban.");
                }
                if (reviewDAO.existsOrderLevelReview(conn, customerUserId, orderId)) {
                    throw new ServiceException("Ban da gui danh gia tong the cho order nay roi.");
                }
                reviewDAO.insert(conn, customerUserId, orderId, null, rating, c);
                conn.commit();
            } catch (ServiceException e) {
                conn.rollback();
                throw e;
            } catch (SQLException e) {
                conn.rollback();
                throw duplicateOrDb("Khong luu duoc danh gia.", e);
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new ServiceException("Loi ket noi CSDL.", e);
        }
    }

    public void submitDishReview(long customerUserId, long orderId, long menuItemId, int rating, String comment)
            throws ServiceException {
        validateRating(rating);
        String c = normalizeComment(comment);
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (reviewDAO.findPaidOrderIdForCustomer(conn, customerUserId, orderId).isEmpty()) {
                    throw new ServiceException(
                            "Chi duoc danh gia order da thanh toan (PAID) va thuoc tai khoan cua ban.");
                }
                if (!reviewDAO.isMenuItemInPaidOrder(conn, customerUserId, orderId, menuItemId)) {
                    throw new ServiceException("Mon nay khong co trong order da thanh toan (hoac dong da huy).");
                }
                if (reviewDAO.existsDishReview(conn, customerUserId, orderId, menuItemId)) {
                    throw new ServiceException("Ban da danh gia mon nay trong order do roi.");
                }
                reviewDAO.insert(conn, customerUserId, orderId, menuItemId, rating, c);
                conn.commit();
            } catch (ServiceException e) {
                conn.rollback();
                throw e;
            } catch (SQLException e) {
                conn.rollback();
                throw duplicateOrDb("Khong luu duoc danh gia mon.", e);
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new ServiceException("Loi ket noi CSDL.", e);
        }
    }

    public List<ReviewDAO.DishOption> listDishOptionsForPaidOrder(long customerUserId, long orderId)
            throws ServiceException {
        try (Connection conn = DBConnection.getConnection()) {
            if (reviewDAO.findPaidOrderIdForCustomer(conn, customerUserId, orderId).isEmpty()) {
                throw new ServiceException("Order khong hop le hoac chua thanh toan.");
            }
            return reviewDAO.listDishOptionsForPaidOrder(conn, customerUserId, orderId);
        } catch (SQLException e) {
            throw new ServiceException("Khong doc duoc danh sach mon trong order.", e);
        }
    }

    private static void validateRating(int rating) throws ServiceException {
        if (rating < RATING_MIN || rating > RATING_MAX) {
            throw new ServiceException("Diem danh gia phai tu " + RATING_MIN + " den " + RATING_MAX + " sao.");
        }
    }

    private static String normalizeComment(String comment) {
        if (comment == null) {
            return null;
        }
        String t = comment.trim();
        return t.isEmpty() ? null : t;
    }

    private static ServiceException duplicateOrDb(String msg, SQLException e) {
        if (e.getErrorCode() == 1062 || (e.getMessage() != null && e.getMessage().contains("Duplicate"))) {
            return new ServiceException("Danh gia trung (co the ban da gui truoc do).", e);
        }
        return new ServiceException(msg, e);
    }
}