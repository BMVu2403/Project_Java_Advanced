package com.restaurant.presentation;

import com.restaurant.dao.OrderDAO;
import com.restaurant.model.OrderLineView;
import com.restaurant.service.ManagerDishApprovalService;
import com.restaurant.service.ServiceException;
import com.restaurant.util.TablePrinter;

import java.util.List;

/** Duyệt / từ chối món theo order (nâng cao 08). */
public class ManagerDishApprovalPresentation {

    private final ConsoleIO io;
    private final ManagerDishApprovalService approvalService = new ManagerDishApprovalService();

    public ManagerDishApprovalPresentation(ConsoleIO io) {
        this.io = io;
    }

    public void run() {
        while (true) {
            System.out.println();
            System.out.println("----- Duyet mon theo ban / order (0 = Quay lai menu Quan ly) -----");
            System.out.println("Quy uoc: do an — quan ly duyet sau READY; do uong — duyet truoc (tru kho khi duyet).");
            System.out.println("1. Xem order OPEN + chon order");
            System.out.println("2. Duyet mot dong (nhap ID dong)");
            System.out.println("3. Tu choi mot dong (nhap ID dong)");
            System.out.println("4. Duyet hang loat moi dong du dieu kien trong order");
            System.out.println("0. Quay lai");
            int c = io.readIntInRange("Chon: ", 0, 4);
            try {
                switch (c) {
                    case 0 -> {
                        return;
                    }
                    case 1 -> pickOrderAndShowLines();
                    case 2 -> approveOne();
                    case 3 -> rejectOne();
                    case 4 -> batchApprove();
                    default -> {
                    }
                }
            } catch (ServiceException e) {
                System.out.println("Loi: " + e.getMessage());
            }
        }
    }

    private long readOrderId() throws ServiceException {
        List<OrderDAO.OpenOrderSummary> open = approvalService.listOpenOrders();
        if (open.isEmpty()) {
            throw new ServiceException("Hien khong co order OPEN nao.");
        }
        System.out.println("--- Order dang mo ---");
        String line = "---------------------------------------------";
        System.out.println(line);
        System.out.printf("%-10s %-10s %s%n", "Order #", "Ban (id)", "Ma ban");
        System.out.println(line);
        for (var s : open) {
            System.out.printf("%-10d %-10d %s%n", s.orderId(), s.tableId(), s.tableCode());
        }
        System.out.println(line);
        return io.readLong("Nhap ma order: ");
    }

    private void pickOrderAndShowLines() throws ServiceException {
        long orderId = readOrderId();
        List<OrderLineView> lines = approvalService.listLinesForOrder(orderId);
        if (lines.isEmpty()) {
            System.out.println("Order khong co dong chi tiet.");
            return;
        }
        TablePrinter.printOrderLinesTable(lines);
    }

    private void approveOne() throws ServiceException {
        long orderId = readOrderId();
        List<OrderLineView> lines = approvalService.listLinesForOrder(orderId);
        TablePrinter.printOrderLinesTable(lines);
        long detailId = io.readLong("ID dong can duyet: ");
        approvalService.approveLine(detailId);
        System.out.println("Da duyet dong #" + detailId + ".");
    }

    private void rejectOne() throws ServiceException {
        long orderId = readOrderId();
        List<OrderLineView> lines = approvalService.listLinesForOrder(orderId);
        TablePrinter.printOrderLinesTable(lines);
        long detailId = io.readLong("ID dong can tu choi: ");
        if (!io.readYesNo("Xac nhan tu choi dong #" + detailId + "? (Y/N): ")) {
            System.out.println("Da huy.");
            return;
        }
        approvalService.rejectLine(detailId);
        System.out.println("Da tu choi (dong chuyen CANCELLED, khong tinh tien).");
    }

    private void batchApprove() throws ServiceException {
        long orderId = readOrderId();
        List<OrderLineView> lines = approvalService.listLinesForOrder(orderId);
        TablePrinter.printOrderLinesTable(lines);
        if (!io.readYesNo("Thu duyet tat ca dong dang Cho duyet QL trong order #" + orderId + "? (Y/N): ")) {
            System.out.println("Da huy.");
            return;
        }
        List<String> errs = approvalService.batchApproveOrder(orderId);
        for (String e : errs) {
            System.out.println(e);
        }
    }
}
