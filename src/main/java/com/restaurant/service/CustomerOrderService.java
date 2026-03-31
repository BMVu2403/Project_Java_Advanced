package com.restaurant.service;

import com.restaurant.dao.DiningTableDAO;
import com.restaurant.dao.MenuItemDAO;
import com.restaurant.dao.OrderDAO;
import com.restaurant.dao.OrderDetailDAO;
import com.restaurant.model.DiningTable;
import com.restaurant.model.MenuItem;
import com.restaurant.model.MenuItemType;
import com.restaurant.model.OrderLineView;
import com.restaurant.model.RestaurantOrder;
import com.restaurant.model.TableStatus;
import com.restaurant.util.DBConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class CustomerOrderService {

    private static final int QTY_MIN = 1;
    private static final int QTY_MAX = 999;

    private final OrderDAO orderDAO = new OrderDAO();
    private final OrderDetailDAO orderDetailDAO = new OrderDetailDAO();
    private final DiningTableDAO diningTableDAO = new DiningTableDAO();
    private final MenuItemDAO menuItemDAO = new MenuItemDAO();

    public List<MenuItem> listActiveMenu() throws ServiceException {
        try {
            return menuItemDAO.findAllActive();
        } catch (SQLException e) {
            throw new ServiceException("Khong tai duoc thuc don.", e);
        }
    }

    public List<DiningTable> listFreeTables() throws ServiceException {
        try {
            return diningTableDAO.findByStatus(TableStatus.FREE);
        } catch (SQLException e) {
            throw new ServiceException("Khong tai duoc danh sach ban.", e);
        }
    }

    public Optional<RestaurantOrder> getOpenOrder(long customerUserId) throws ServiceException {
        try {
            return orderDAO.findOpenOrderForCustomer(customerUserId);
        } catch (SQLException e) {
            throw new ServiceException("Khong doc duoc phien order.", e);
        }
    }

    public Optional<DiningTable> getTable(long tableId) throws ServiceException {
        try {
            return diningTableDAO.findById(tableId);
        } catch (SQLException e) {
            throw new ServiceException("Khong doc duoc thong tin ban.", e);
        }
    }

    /**
     * Chọn bàn trống, tạo order OPEN, đánh dấu bàn OCCUPIED (một transaction).
     */
    public long startSessionAtTable(long customerUserId, long tableId) throws ServiceException {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (orderDAO.findOpenOrderForCustomer(conn, customerUserId).isPresent()) {
                    throw new ServiceException(
                            "Ban dang co phien order dang mo. Hay goi mon hoac hoan tat truoc khi chon ban khac.");
                }
                Optional<DiningTable> tableOpt = diningTableDAO.findById(conn, tableId);
                if (tableOpt.isEmpty()) {
                    throw new ServiceException("Khong tim thay ban.");
                }
                if (tableOpt.get().getStatus() != TableStatus.FREE) {
                    throw new ServiceException(
                            "Ban nay dang OCCUPIED (dang co khach). Chi duoc chon ban co trang thai Trong trong danh sach muc 2.");
                }
                int updated = diningTableDAO.updateStatusIf(conn, tableId, TableStatus.FREE, TableStatus.OCCUPIED);
                if (updated != 1) {
                    throw new ServiceException("Ban vua duoc nguoi khac chon. Vui long chon ban khac.");
                }
                long orderId = orderDAO.insertOpenOrder(conn, tableId, customerUserId);
                conn.commit();
                return orderId;
            } catch (ServiceException e) {
                conn.rollback();
                throw e;
            } catch (Exception e) {
                conn.rollback();
                throw new ServiceException("Khong tao duoc phien tai ban.", e);
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new ServiceException("Loi ket noi CSDL.", e);
        }
    }

    public void addOrderLine(long customerUserId, long menuItemId, int quantity) throws ServiceException {
        if (quantity < QTY_MIN || quantity > QTY_MAX) {
            throw new ServiceException("So luong phai tu " + QTY_MIN + " den " + QTY_MAX + ".");
        }
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Optional<RestaurantOrder> orderOpt = orderDAO.findOpenOrderForCustomer(conn, customerUserId);
                if (orderOpt.isEmpty()) {
                    throw new ServiceException("Ban chua chon ban. Vui long chon ban trong truoc khi goi mon.");
                }
                RestaurantOrder order = orderOpt.get();
                Optional<MenuItem> itemOpt = menuItemDAO.findById(conn, menuItemId);
                if (itemOpt.isEmpty() || !itemOpt.get().isActive()) {
                    throw new ServiceException("Mon khong ton tai hoac da ngung phuc vu.");
                }
                MenuItem item = itemOpt.get();
                if (item.getItemType() == MenuItemType.DRINK) {
                    Integer stock = item.getStockQuantity();
                    if (stock == null || stock < quantity) {
                        throw new ServiceException(
                                "Khong du ton kho do uong cho so luong ban chon (chi kiem tra; tru kho khi quan ly duyet).");
                    }
                }
                orderDetailDAO.insertLine(conn, order.getId(), menuItemId, quantity, item.getPrice());
                orderDAO.recalculateTotalAmount(conn, order.getId());
                conn.commit();
            } catch (ServiceException e) {
                conn.rollback();
                throw e;
            } catch (Exception e) {
                conn.rollback();
                throw new ServiceException("Khong them duoc mon vao order.", e);
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new ServiceException("Loi ket noi CSDL.", e);
        }
    }

    public List<OrderLineView> listMyOrderLines(long customerUserId) throws ServiceException {
        try {
            Optional<RestaurantOrder> orderOpt = orderDAO.findOpenOrderForCustomer(customerUserId);
            if (orderOpt.isEmpty()) {
                return List.of();
            }
            return orderDetailDAO.listLinesForCustomerOrder(orderOpt.get().getId(), customerUserId);
        } catch (SQLException e) {
            throw new ServiceException("Khong doc duoc chi tiet order.", e);
        }
    }

    public void cancelOrderLine(long customerUserId, long orderDetailId) throws ServiceException {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Optional<OrderDetailDAO.PendingLineInfo> infoOpt = orderDetailDAO.findPendingLineForCustomer(conn,
                        orderDetailId, customerUserId);
                if (infoOpt.isEmpty()) {
                    throw new ServiceException(
                            "Khong huy duoc: dong khong ton tai, khong thuoc order cua ban, hoac mon da chuyen khoi trang thai PENDING.");
                }
                OrderDetailDAO.PendingLineInfo info = infoOpt.get();
                int n = orderDetailDAO.markCancelledIfPending(conn, orderDetailId, customerUserId);
                if (n != 1) {
                    throw new ServiceException("Khong huy duoc (trang thai da thay doi).");
                }
                orderDAO.recalculateTotalAmount(conn, info.getOrderId());
                conn.commit();
            } catch (ServiceException e) {
                conn.rollback();
                throw e;
            } catch (Exception e) {
                conn.rollback();
                throw new ServiceException("Loi khi huy mon.", e);
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new ServiceException("Loi ket noi CSDL.", e);
        }
    }
}