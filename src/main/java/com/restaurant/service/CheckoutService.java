package com.restaurant.service;

import com.restaurant.dao.DiningTableDAO;
import com.restaurant.dao.OrderDAO;
import com.restaurant.dao.OrderDetailDAO;
import com.restaurant.model.CheckoutInvoice;
import com.restaurant.model.OrderLineStatus;
import com.restaurant.model.OrderLineView;
import com.restaurant.model.RestaurantOrder;
import com.restaurant.util.DBConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Thanh toán: chỉ khi mọi dòng không bị hủy đã ở trạng thái SERVED.
 * Khách chỉ thanh toán order OPEN của chính mình; quản lý thanh toán theo mã
 * order OPEN bất kỳ.
 */
public class CheckoutService {

    public record OpenOrderPreview(RestaurantOrder order, List<OrderLineView> lines) {
    }

    private final OrderDAO orderDAO = new OrderDAO();
    private final OrderDetailDAO orderDetailDAO = new OrderDetailDAO();
    private final DiningTableDAO diningTableDAO = new DiningTableDAO();

    public CheckoutInvoice checkoutForCustomer(long customerUserId) throws ServiceException {
        try {
            Optional<RestaurantOrder> orderOpt = orderDAO.findOpenOrderForCustomer(customerUserId);
            if (orderOpt.isEmpty()) {
                throw new ServiceException("Ban khong co order dang mo de thanh toan.");
            }
            return checkoutOrderInTransaction(orderOpt.get().getId());
        } catch (SQLException e) {
            throw new ServiceException("Loi CSDL khi thanh toan.", e);
        }
    }

    public OpenOrderPreview loadOpenOrderPreview(long orderId) throws ServiceException {
        try {
            Optional<RestaurantOrder> o = orderDAO.findOpenOrderById(orderId);
            if (o.isEmpty()) {
                throw new ServiceException("Khong co order OPEN voi id = " + orderId + ".");
            }
            List<OrderLineView> lines = orderDetailDAO.listLinesForOrder(orderId);
            return new OpenOrderPreview(o.get(), lines);
        } catch (SQLException e) {
            throw new ServiceException("Khong tai duoc order.", e);
        }
    }

    public CheckoutInvoice checkoutAsManager(long orderId) throws ServiceException {
        try (Connection conn = DBConnection.getConnection()) {
            Optional<RestaurantOrder> orderOpt = orderDAO.findOpenById(conn, orderId);
            if (orderOpt.isEmpty()) {
                throw new ServiceException("Khong tim thay order OPEN co id = " + orderId + ".");
            }
        } catch (SQLException e) {
            throw new ServiceException("Loi CSDL.", e);
        }
        return checkoutOrderInTransaction(orderId);
    }

    private CheckoutInvoice checkoutOrderInTransaction(long orderId) throws ServiceException {
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Optional<RestaurantOrder> orderOpt = orderDAO.findOpenById(conn, orderId);
                if (orderOpt.isEmpty()) {
                    throw new ServiceException("Order khong con o trang thai OPEN.");
                }
                RestaurantOrder order = orderOpt.get();
                List<OrderLineView> lines = orderDetailDAO.listLinesForOrder(conn, orderId);
                assertReadyForCheckout(lines);

                int paid = orderDAO.markOrderPaidIfOpen(conn, orderId);
                if (paid != 1) {
                    throw new ServiceException("Khong the xac nhan thanh toan (order da dong hoac khong ton tai).");
                }
                diningTableDAO.forceFree(conn, order.getTableId());
                conn.commit();
            } catch (ServiceException e) {
                conn.rollback();
                throw e;
            } catch (Exception e) {
                conn.rollback();
                throw new ServiceException("Thanh toan that bai.", e);
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new ServiceException("Loi ket noi CSDL.", e);
        }
        return buildInvoice(orderId);
    }

    private static void assertReadyForCheckout(List<OrderLineView> lines) throws ServiceException {
        if (lines.isEmpty()) {
            throw new ServiceException("Order khong co dong nao — khong the thanh toan.");
        }
        boolean anyBillable = false;
        for (OrderLineView v : lines) {
            if (v.getLineStatus() == OrderLineStatus.CANCELLED) {
                continue;
            }
            anyBillable = true;
            if (v.getLineStatus() != OrderLineStatus.SERVED) {
                throw new ServiceException(
                        "Chua the thanh toan: con mon chua phuc vu xong (mon \"" + v.getMenuItemName()
                                + "\" dang: " + orderLineStatusLabel(v.getLineStatus())
                                + "). Quy uoc: tat ca mon (tru da huy) phai o trang thai SERVED.");
            }
        }
        if (!anyBillable) {
            throw new ServiceException("Tat ca mon da huy — khong co khoan phai tra. Lien he quan ly de dong phien.");
        }
    }

    private static String orderLineStatusLabel(OrderLineStatus s) {
        return switch (s) {
            case PENDING -> "Cho";
            case COOKING -> "Dang nau";
            case READY -> "San sang";
            case SERVED -> "Da phuc vu";
            case CANCELLED -> "Da huy";
        };
    }

    private CheckoutInvoice buildInvoice(long orderId) throws ServiceException {
        try {
            RestaurantOrder o = orderDAO.findById(orderId)
                    .orElseThrow(() -> new ServiceException("Khong doc lai duoc order sau thanh toan."));
            if (o.getCheckedOutAt() == null) {
                throw new ServiceException("Du lieu checkout khong day du.");
            }
            var table = diningTableDAO.findById(o.getTableId())
                    .orElseThrow(() -> new ServiceException("Khong doc duoc thong tin ban."));
            List<OrderLineView> all = orderDetailDAO.listLinesForOrder(orderId);
            List<OrderLineView> billable = all.stream()
                    .filter(l -> l.getLineStatus() != OrderLineStatus.CANCELLED)
                    .collect(Collectors.toCollection(ArrayList::new));
            CheckoutInvoice inv = new CheckoutInvoice();
            inv.setOrderId(o.getId());
            inv.setTableCode(table.getTableCode());
            inv.setCheckedOutAt(o.getCheckedOutAt());
            inv.setTotalAmount(o.getTotalAmount());
            inv.setBillableLines(billable);
            return inv;
        } catch (SQLException e) {
            throw new ServiceException("Loi khi tao hoa don.", e);
        }
    }
}