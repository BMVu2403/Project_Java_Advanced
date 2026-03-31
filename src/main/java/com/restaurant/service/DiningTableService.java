package com.restaurant.service;

import com.restaurant.dao.DiningTableDAO;
import com.restaurant.model.DiningTable;
import com.restaurant.model.TableStatus;

import java.sql.SQLException;
import java.util.List;

public class DiningTableService {

    public static final int CODE_MIN_LEN = 1;
    public static final int CODE_MAX_LEN = 50;
    private static final int CAPACITY_MIN = 1;
    private static final int CAPACITY_MAX = 500;

    private final DiningTableDAO diningTableDAO = new DiningTableDAO();

    public List<DiningTable> listAll() throws ServiceException {
        try {
            return diningTableDAO.findAll();
        } catch (SQLException e) {
            throw new ServiceException("Khong doc duoc danh sach ban.", e);
        }
    }

    public List<DiningTable> searchByCode(String keyword) throws ServiceException {
        if (keyword == null || keyword.isBlank()) {
            throw new ServiceException("Ma ban tim kiem khong duoc de trong.");
        }
        try {
            return diningTableDAO.searchByCodeContains(keyword.trim());
        } catch (SQLException e) {
            throw new ServiceException("Loi khi tim ban.", e);
        }
    }

    public DiningTable getById(long id) throws ServiceException {
        try {
            var opt = diningTableDAO.findById(id);
            if (opt.isEmpty()) {
                throw new ServiceException("Khong tim thay ban co id = " + id + ".");
            }
            return opt.get();
        } catch (SQLException e) {
            throw new ServiceException("Loi khi doc ban.", e);
        }
    }

    public long add(String tableCode, int capacity) throws ServiceException {
        validateCode(tableCode);
        validateCapacity(capacity);
        String code = tableCode.trim();
        try {
            if (diningTableDAO.existsTableCode(code, null)) {
                throw new ServiceException("Ma ban \"" + code + "\" da ton tai.");
            }
            return diningTableDAO.insert(code, capacity);
        } catch (SQLException e) {
            throw new ServiceException("Khong them duoc ban.", e);
        }
    }

    public void update(long id, String tableCode, int capacity) throws ServiceException {
        validateCode(tableCode);
        validateCapacity(capacity);
        String code = tableCode.trim();
        try {
            if (diningTableDAO.findById(id).isEmpty()) {
                throw new ServiceException("Khong tim thay ban co id = " + id + ".");
            }
            if (diningTableDAO.existsTableCode(code, id)) {
                throw new ServiceException("Ma ban \"" + code + "\" da duoc ban khac su dung.");
            }
            if (!diningTableDAO.update(id, code, capacity)) {
                throw new ServiceException("Cap nhat ban that bai.");
            }
        } catch (SQLException e) {
            throw new ServiceException("Loi khi cap nhat ban.", e);
        }
    }

    public void delete(long id) throws ServiceException {
        try {
            var opt = diningTableDAO.findById(id);
            if (opt.isEmpty()) {
                throw new ServiceException("Khong tim thay ban co id = " + id + ".");
            }
            DiningTable t = opt.get();
            if (t.getStatus() == TableStatus.OCCUPIED) {
                throw new ServiceException("Khong xoa ban dang co khach (OCCUPIED).");
            }
            if (diningTableDAO.countOrdersForTable(id) > 0) {
                throw new ServiceException("Khong xoa duoc: ban da co lich su hoa don (rang buoc CSDL).");
            }
            if (!diningTableDAO.delete(id)) {
                throw new ServiceException("Xoa ban that bai.");
            }
        } catch (SQLException e) {
            throw new ServiceException("Loi khi xoa ban (co the con du lieu lien quan).", e);
        }
    }

    private void validateCode(String code) throws ServiceException {
        if (code == null || code.isBlank()) {
            throw new ServiceException("Ma ban khong duoc de trong.");
        }
        String c = code.trim();
        if (c.length() < CODE_MIN_LEN || c.length() > CODE_MAX_LEN) {
            throw new ServiceException("Ma ban phai tu " + CODE_MIN_LEN + " den " + CODE_MAX_LEN + " ky tu.");
        }
    }

    private void validateCapacity(int capacity) throws ServiceException {
        if (capacity < CAPACITY_MIN || capacity > CAPACITY_MAX) {
            throw new ServiceException("Suc chua phai tu " + CAPACITY_MIN + " den " + CAPACITY_MAX + ".");
        }
    }
}