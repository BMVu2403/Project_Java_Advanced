package com.restaurant.service;

import com.restaurant.dao.MenuItemDAO;
import com.restaurant.model.MenuItem;
import com.restaurant.model.MenuItemType;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class MenuItemService {

    public static final int NAME_MIN_LEN = 2;
    public static final int NAME_MAX_LEN = 200;
    private static final BigDecimal PRICE_MAX = new BigDecimal("999999999.99");
    private static final int STOCK_MAX = 10_000_000;

    private final MenuItemDAO menuItemDAO = new MenuItemDAO();

    public List<MenuItem> listAll() throws ServiceException {
        try {
            return menuItemDAO.findAll();
        } catch (SQLException e) {
            throw new ServiceException("Khong doc duoc thuc don.", e);
        }
    }

    public List<MenuItem> search(String keyword) throws ServiceException {
        if (keyword == null || keyword.isBlank()) {
            throw new ServiceException("Tu khoa tim kiem khong duoc de trong.");
        }
        try {
            return menuItemDAO.searchByNameContains(keyword.trim());
        } catch (SQLException e) {
            throw new ServiceException("Loi khi tim kiem mon.", e);
        }
    }

    public MenuItem getById(long id) throws ServiceException {
        try {
            var opt = menuItemDAO.findById(id);
            if (opt.isEmpty()) {
                throw new ServiceException("Khong tim thay mon co id = " + id + ".");
            }
            return opt.get();
        } catch (SQLException e) {
            throw new ServiceException("Loi khi doc mon.", e);
        }
    }

    public long add(String name, MenuItemType type, BigDecimal price, Integer stockQuantity) throws ServiceException {
        validateName(name);
        validatePrice(price);
        Integer stock = normalizeStock(type, stockQuantity);
        try {
            return menuItemDAO.insert(name.trim(), type, price, stock);
        } catch (SQLException e) {
            throw new ServiceException("Khong them duoc mon.", e);
        }
    }

    public void update(long id, String name, MenuItemType type, BigDecimal price, Integer stockQuantity)
            throws ServiceException {
        validateName(name);
        validatePrice(price);
        Integer stock = normalizeStock(type, stockQuantity);
        try {
            if (menuItemDAO.findById(id).isEmpty()) {
                throw new ServiceException("Khong tim thay mon co id = " + id + ".");
            }
            if (!menuItemDAO.update(id, name.trim(), type, price, stock)) {
                throw new ServiceException("Cap nhat mon that bai.");
            }
        } catch (SQLException e) {
            throw new ServiceException("Loi khi cap nhat mon.", e);
        }
    }

    public void softDelete(long id) throws ServiceException {
        try {
            if (menuItemDAO.findById(id).isEmpty()) {
                throw new ServiceException("Khong tim thay mon co id = " + id + ".");
            }
            if (!menuItemDAO.softDelete(id)) {
                throw new ServiceException("Xoa mon that bai.");
            }
        } catch (SQLException e) {
            throw new ServiceException("Loi khi xoa mon.", e);
        }
    }

    private void validateName(String name) throws ServiceException {
        if (name == null || name.isBlank()) {
            throw new ServiceException("Ten mon khong duoc de trong.");
        }
        String t = name.trim();
        if (t.length() < NAME_MIN_LEN || t.length() > NAME_MAX_LEN) {
            throw new ServiceException("Ten mon phai tu " + NAME_MIN_LEN + " den " + NAME_MAX_LEN + " ky tu.");
        }
    }

    private void validatePrice(BigDecimal price) throws ServiceException {
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceException("Gia phai la so duong.");
        }
        if (price.compareTo(PRICE_MAX) > 0) {
            throw new ServiceException("Gia vuot qua gioi han cho phep.");
        }
    }

    private Integer normalizeStock(MenuItemType type, Integer stockQuantity) throws ServiceException {
        if (type == MenuItemType.FOOD) {
            return null;
        }
        if (stockQuantity == null) {
            throw new ServiceException("Do uong can nhap so luong ton kho (>= 0).");
        }
        if (stockQuantity < 0 || stockQuantity > STOCK_MAX) {
            throw new ServiceException("Ton kho khong hop le (0 - " + STOCK_MAX + ").");
        }
        return stockQuantity;
    }
}