package com.restaurant.presentation;

import com.restaurant.model.DiningTable;
import com.restaurant.model.User;
import com.restaurant.service.CheckoutService;
import com.restaurant.service.CustomerOrderService;
import com.restaurant.service.ReviewService;
import com.restaurant.service.ServiceException;
import com.restaurant.util.TablePrinter;

public class CustomerPresentation {

    private final ConsoleIO io;
    private final CustomerOrderService orderService = new CustomerOrderService();
    private final CheckoutService checkoutService = new CheckoutService();
    private final ReviewService reviewService = new ReviewService();

    public CustomerPresentation(ConsoleIO io) {
        this.io = io;
    }

    public void run(User customer) {
        long customerId = customer.getId();
        while (true) {
            System.out.println();
            System.out.println("========== Khach hang : " + customer.getUsername() + " (0 = Dang xuat) ==========");
            System.out.println("Chon ban, goi mon, thanh toan hoac danh gia; 0 = dang xuat.");
            try {
                printSessionLine(customerId);
            } catch (ServiceException e) {
                System.out.println("(Khong tai trang thai phien: " + e.getMessage() + ")");
            }
            System.out.println("1. Xem thuc don (dang phuc vu)");
            System.out.println("2. Chon ban trong : bat dau phien goi mon");
            System.out.println("3. Goi mon (can da chon ban)");
            System.out.println("4. Theo doi mon da goi");
            System.out.println("5. Huy mon (PENDING bep + chua duyet quan ly)");
            System.out.println("6. Thanh toan : in hoa don (phien OPEN cua ban)");
            System.out.println("7. Danh gia dich vu (sau khi order da PAID)");
            System.out.println("0. Dang xuat");
            int choice = io.readIntInRange("Chon: ", 0, 7);
            if (choice == 0) {
                return;
            }
            try {
                switch (choice) {
                    case 1 -> viewMenu();
                    case 2 -> chooseTable(customerId);
                    case 3 -> placeOrder(customerId);
                    case 4 -> trackOrder(customerId);
                    case 5 -> cancelLine(customerId);
                    case 6 -> checkoutCustomer(customerId);
                    case 7 -> {
                        reviewLoop(customerId);
                    }
                    default -> {
                    }
                }
            } catch (ServiceException e) {
                System.out.println("Loi: " + e.getMessage());
            }
        }
    }

    private void printSessionLine(long customerId) throws ServiceException {
        var orderOpt = orderService.getOpenOrder(customerId);
        if (orderOpt.isEmpty()) {
            System.out.println("-> Chua co phien: chon ban trong (muc 2) truoc khi goi mon.");
            return;
        }
        var order = orderOpt.get();
        var tableOpt = orderService.getTable(order.getTableId());
        String code = tableOpt.map(DiningTable::getTableCode).orElse("?");
        System.out.println("-> Phien hien tai: Order #" + order.getId() + " | Ban " + code);
    }

    private void viewMenu() throws ServiceException {
        var items = orderService.listActiveMenu();
        TablePrinter.printCustomerMenu(items);
    }

    private void chooseTable(long customerId) throws ServiceException {
        var free = orderService.listFreeTables();
        if (free.isEmpty()) {
            System.out.println("Hien khong co ban trong.");
            return;
        }
        System.out.println("Danh sach ban dang trong (chi nhap ID co trong bang):");
        TablePrinter.printDiningTablesTable(free);
        long tableId = io.readLong("Nhap ID ban muon ngoi: ");
        long orderId = orderService.startSessionAtTable(customerId, tableId);
        System.out.println("Da chon ban va tao order. Ma phien: #" + orderId);
    }

    private void placeOrder(long customerId) throws ServiceException {
        var menu = orderService.listActiveMenu();
        if (menu.isEmpty()) {
            System.out.println("Khong co mon de goi.");
            return;
        }
        TablePrinter.printCustomerMenu(menu);
        long itemId = io.readLong("ID mon can goi: ");
        int qty = io.readIntInRange("So luong (1-999): ", 1, 999);
        orderService.addOrderLine(customerId, itemId, qty);
        System.out.println("Da them mon vao order.");
    }

    private void trackOrder(long customerId) throws ServiceException {
        var lines = orderService.listMyOrderLines(customerId);
        if (lines.isEmpty()) {
            System.out.println("Ban chua co order hoac order chua co mon.");
            return;
        }
        TablePrinter.printOrderLinesTable(lines);
    }

    private void cancelLine(long customerId) throws ServiceException {
        var lines = orderService.listMyOrderLines(customerId);
        if (lines.isEmpty()) {
            System.out.println("Khong co dong nao de huy.");
            return;
        }
        TablePrinter.printOrderLinesTable(lines);
        long detailId = io.readLong("Nhap ID dong (cot ID dong) muon huy: ");
        orderService.cancelOrderLine(customerId, detailId);
        System.out.println("Da huy dong order (trang thai CANCELLED).");
    }

    private void checkoutCustomer(long customerId) throws ServiceException {
        var lines = orderService.listMyOrderLines(customerId);
        if (lines.isEmpty()) {
            System.out.println("Ban chua co order hoac order chua co mon — khong the thanh toan.");
            return;
        }
        System.out.println("--- Chi tiet order (truoc khi thanh toan) ---");
        TablePrinter.printOrderLinesTable(lines);
        System.out.printf("Tam tinh (bo qua mon da huy): %s%n",
                TablePrinter.formatMoney(TablePrinter.sumBillableSubtotal(lines)));
        System.out.println("Quy uoc: chi thanh toan khi moi mon (tru da huy) da SERVED.");
        if (!io.readYesNo("Xac nhan thanh toan? (Y/N): ")) {
            System.out.println("Da huy.");
            return;
        }
        var inv = checkoutService.checkoutForCustomer(customerId);
        TablePrinter.printCheckoutInvoice(inv);
        System.out.println("Da thanh toan. Ban duoc giai phong : co the chon ban moi (muc 2).");
    }

    private void reviewLoop(long customerId) {
        while (true) {
            System.out.println();
            System.out.println("----- Danh gia (0 = Quay lai menu Khach) -----");
            System.out.println("1. Xem order da thanh toan (PAID)");
            System.out.println("2. Danh gia tong the nha hang (theo mot order PAID)");
            System.out.println("3. Danh gia mot mon da dung (trong order PAID)");
            System.out.println("0. Quay lai");
            int c = io.readIntInRange("Chon: ", 0, 3);
            if (c == 0) {
                return;
            }
            try {
                if (c == 1) {
                    var paid = reviewService.listPaidOrdersForCustomer(customerId);
                    TablePrinter.printPaidOrdersSummary(paid);
                    continue;
                }
                if (c == 2) {
                    var paid = reviewService.listPaidOrdersForCustomer(customerId);
                    if (paid.isEmpty()) {
                        System.out.println("Chua co order PAID.");
                        continue;
                    }
                    TablePrinter.printPaidOrdersSummary(paid);
                    long orderId = io.readLong("Ma order can danh gia tong the: ");
                    int rating = io.readIntInRange("Diem (1-5 sao, bat buoc): ", 1, 5);
                    System.out.println("Binh luan (tuy chon — Enter de bo qua):");
                    String comment = io.readLine("Binh luan: ").trim();
                    reviewService.submitOrderLevelReview(customerId, orderId, rating,
                            comment.isEmpty() ? null : comment);
                    System.out.println("Da gui danh gia tong the.");
                    continue;
                }
                var paid = reviewService.listPaidOrdersForCustomer(customerId);
                if (paid.isEmpty()) {
                    System.out.println("Chua co order PAID.");
                    continue;
                }
                TablePrinter.printPaidOrdersSummary(paid);
                long orderId = io.readLong("Ma order chua mon can danh gia: ");
                var dishes = reviewService.listDishOptionsForPaidOrder(customerId, orderId);
                TablePrinter.printDishReviewOptions(dishes);
                if (dishes.isEmpty()) {
                    continue;
                }
                long menuItemId = io.readLong("ID mon (cot ID mon): ");
                int rating = io.readIntInRange("Diem (1-5 sao, bat buoc): ", 1, 5);
                System.out.println("Binh luan (tuy chon — Enter de bo qua):");
                String comment = io.readLine("Binh luan: ").trim();
                reviewService.submitDishReview(customerId, orderId, menuItemId, rating,
                        comment.isEmpty() ? null : comment);
                System.out.println("Da gui danh gia mon.");
            } catch (ServiceException e) {
                System.out.println("Loi: " + e.getMessage());
            }
        }
    }
}