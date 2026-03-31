package com.restaurant.service;

import com.restaurant.dao.MenuItemDAO;
import com.restaurant.dao.OrderDAO;
import com.restaurant.dao.OrderDetailDAO;
import com.restaurant.model.ManagerApproval;
import com.restaurant.model.MenuItemType;
import com.restaurant.model.OrderLineStatus;
import com.restaurant.model.OrderLineView;
import com.restaurant.util.DBConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Duyệt / từ chối món (08): đồ ăn sau READY; đồ uống trước bếp + trừ kho khi
 * duyệt.
 */
public class ManagerDishApprovalService {

    private final OrderDAO orderDAO = new OrderDAO();
    private final OrderDetailDAO orderDetailDAO = new OrderDetailDAO();
    private final MenuItemDAO menuItemDAO = new MenuItemDAO();

    public List<OrderDAO.OpenOrderSummary> listOpenOrders() throws ServiceException {
        try {
            return orderDAO.listOpenOrderSummaries();
        } catch (SQLException e) {
            throw new ServiceException("Khong tai duoc danh sach order dang mo.", e);
        }
    }

    public List<OrderLineView> listLinesForOrder(long orderId) throws ServiceException {
        try {
            return orderDetailDAO.listLinesForOrder(orderId);
        } catch (SQLException e) {
            throw new ServiceException("Khong tai duoc chi tiet order.", e);
        }
    }

    public void approveLine(long detailId) throws ServiceException {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                OrderDetailDAO.DetailApprovalRow row = orderDetailDAO.findDetailApprovalRow(conn, detailId)
                        .orElseThrow(() -> new ServiceException("Khong tim thay dong hoac order khong con OPEN."));
                if (row.managerApproval() != ManagerApproval.PENDING) {
                    throw new ServiceException("Dong nay khong o trang thai cho duyet (PENDING).");
                }
                if (row.itemType() == MenuItemType.FOOD) {
                    if (row.lineStatus() != OrderLineStatus.READY) {
                        throw new ServiceException(
                                "Do an chi duyet khi bep da nau xong (trang thai READY). Hien tai: "
                                        + lineStatusLabel(row.lineStatus()) + ".");
                    }
                    if (orderDetailDAO.approveFoodIfReadyPending(conn, detailId) != 1) {
                        throw new ServiceException("Khong cap nhat duoc duyet do an (trang thai co the da doi).");
                    }
                } else {
                    if (row.lineStatus() != OrderLineStatus.PENDING) {
                        throw new ServiceException(
                                "Do uong chi duyet khi dong dang PENDING. Hien tai: "
                                        + lineStatusLabel(row.lineStatus()) + ".");
                    }
                    if (!menuItemDAO.decrementDrinkStock(conn, row.menuItemId(), row.quantity())) {
                        throw new ServiceException(
                                "Khong du ton kho do uong cho so luong da goi — khong the duyet.");
                    }
                    if (orderDetailDAO.approveDrinkIfPending(conn, detailId) != 1) {
                        throw new ServiceException("Khong cap nhat duoc duyet do uong (trang thai co the da doi).");
                    }
                }
                orderDAO.recalculateTotalAmount(conn, row.orderId());
                conn.commit();
            } catch (ServiceException e) {
                conn.rollback();
                throw e;
            } catch (Exception e) {
                conn.rollback();
                throw new ServiceException("Loi khi duyet mon.", e);
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new ServiceException("Loi ket noi CSDL.", e);
        }
    }

    public void rejectLine(long detailId) throws ServiceException {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                OrderDetailDAO.DetailApprovalRow row = orderDetailDAO.findDetailApprovalRow(conn, detailId)
                        .orElseThrow(() -> new ServiceException("Khong tim thay dong hoac order khong con OPEN."));
                if (row.managerApproval() != ManagerApproval.PENDING) {
                    throw new ServiceException("Chi tu choi duoc dong dang cho duyet (PENDING).");
                }
                if (row.lineStatus() == OrderLineStatus.SERVED || row.lineStatus() == OrderLineStatus.CANCELLED) {
                    throw new ServiceException("Khong the tu choi dong da SERVED hoac CANCELLED.");
                }
                int n = orderDetailDAO.rejectIfManagerPending(conn, detailId);
                if (n != 1) {
                    throw new ServiceException("Khong tu choi duoc (trang thai co the da doi).");
                }
                orderDAO.recalculateTotalAmount(conn, row.orderId());
                conn.commit();
            } catch (ServiceException e) {
                conn.rollback();
                throw e;
            } catch (Exception e) {
                conn.rollback();
                throw new ServiceException("Loi khi tu choi mon.", e);
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new ServiceException("Loi ket noi CSDL.", e);
        }
    }

    /**
     * Thử duyệt từng dòng đủ điều kiện trong order; gom thông báo lỗi từng dòng.
     *
     * @return danh sách lỗi (rỗng nếu mọi dòng đều OK hoặc không có dòng nào thử)
     */
    public List<String> batchApproveOrder(long orderId) throws ServiceException {
        List<OrderLineView> lines;
        try {
            lines = orderDetailDAO.listLinesForOrder(orderId);
        } catch (SQLException e) {
            throw new ServiceException("Khong doc duoc chi tiet order.", e);
        }
        List<String> errors = new ArrayList<>();
        int attempted = 0;
        for (OrderLineView v : lines) {
            if (v.getManagerApproval() != ManagerApproval.PENDING) {
                continue;
            }
            attempted++;
            try {
                approveLine(v.getDetailId());
            } catch (ServiceException e) {
                errors.add("Dong #" + v.getDetailId() + " (" + v.getMenuItemName() + "): " + e.getMessage());
            }
        }
        if (attempted == 0 && errors.isEmpty()) {
            errors.add("Khong co dong nao dang cho duyet (PENDING) trong order nay.");
        }
        return errors;
    }

    private static String lineStatusLabel(OrderLineStatus s) {
        return switch (s) {
            case PENDING -> "Cho";
            case COOKING -> "Dang nau";
            case READY -> "San sang";
            case SERVED -> "Da phuc vu";
            case CANCELLED -> "Da huy";
        };
    }
}