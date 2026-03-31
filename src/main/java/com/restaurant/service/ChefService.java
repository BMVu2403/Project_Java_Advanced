package com.restaurant.service;

import com.restaurant.dao.OrderDetailDAO;
import com.restaurant.model.ChefKitchenLine;
import com.restaurant.model.ManagerApproval;
import com.restaurant.model.MenuItemType;
import com.restaurant.model.OrderLineStatus;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class ChefService {

    private final OrderDetailDAO orderDetailDAO = new OrderDetailDAO();

    public List<ChefKitchenLine> listKitchenQueue() throws ServiceException {
        try {
            return orderDetailDAO.listKitchenQueue();
        } catch (SQLException e) {
            throw new ServiceException("Khong tai duoc hang doi bep.", e);
        }
    }

    /**
     * Đồ ăn: nấu khi quản lý chưa duyệt; READY→SERVED chỉ khi đã duyệt.
     * Đồ uống: chỉ xử lý sau khi quản lý duyệt (đã trừ kho).
     */
    public void advanceLineStatus(long orderDetailId) throws ServiceException {
        try {
            Optional<ChefKitchenLine> opt = orderDetailDAO.findOpenKitchenLine(orderDetailId);
            if (opt.isEmpty()) {
                throw new ServiceException("Khong tim thay dong, order da dong, hoac mon da xu ly xong.");
            }
            ChefKitchenLine line = opt.get();
            OrderLineStatus cur = line.getLineStatus();
            if (cur == OrderLineStatus.CANCELLED) {
                throw new ServiceException("Dong da huy — khong cap nhat duoc.");
            }
            if (cur == OrderLineStatus.SERVED) {
                throw new ServiceException("Mon da phuc vu — khong can cap nhat them.");
            }
            MenuItemType type = line.getItemType();
            ManagerApproval ma = line.getManagerApproval();

            if (type == MenuItemType.DRINK && ma != ManagerApproval.APPROVED) {
                throw new ServiceException("Do uong chua duoc quan ly duyet — khong the xu ly o bep.");
            }

            if (type == MenuItemType.FOOD && cur == OrderLineStatus.READY && ma == ManagerApproval.PENDING) {
                throw new ServiceException(
                        "Do an da nau xong (READY) — cho quan ly duyet truoc khi chuyen sang Da phuc vu (SERVED).");
            }

            Optional<OrderLineStatus> next = nextStep(cur);
            if (next.isEmpty()) {
                throw new ServiceException("Trang thai hien tai khong the chuyen buoc tiep theo.");
            }

            int updated;
            if (type == MenuItemType.FOOD) {
                if (cur == OrderLineStatus.READY && ma == ManagerApproval.APPROVED) {
                    updated = orderDetailDAO.advanceFoodReadyToServed(orderDetailId);
                } else {
                    updated = orderDetailDAO.advanceFoodCooking(orderDetailId, cur, next.get());
                }
            } else {
                updated = orderDetailDAO.advanceDrinkLine(orderDetailId, cur, next.get());
            }
            if (updated != 1) {
                throw new ServiceException("Cap nhat that bai (trang thai co the da doi boi thao tac khac).");
            }
        } catch (SQLException e) {
            throw new ServiceException("Loi CSDL khi cap nhat trang thai.", e);
        }
    }

    private static Optional<OrderLineStatus> nextStep(OrderLineStatus current) {
        return switch (current) {
            case PENDING -> Optional.of(OrderLineStatus.COOKING);
            case COOKING -> Optional.of(OrderLineStatus.READY);
            case READY -> Optional.of(OrderLineStatus.SERVED);
            default -> Optional.empty();
        };
    }
}