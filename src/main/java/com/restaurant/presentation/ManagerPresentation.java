package com.restaurant.presentation;

import com.restaurant.model.MenuItem;
import com.restaurant.model.MenuItemType;
import com.restaurant.model.User;
import com.restaurant.service.CheckoutService;
import com.restaurant.service.DiningTableService;
import com.restaurant.service.MenuItemService;
import com.restaurant.service.ServiceException;
import com.restaurant.util.TablePrinter;

import java.util.List;

public class ManagerPresentation {

    private final ConsoleIO io;
    private final MenuItemService menuItemService = new MenuItemService();
    private final DiningTableService diningTableService = new DiningTableService();
    private final CheckoutService checkoutService = new CheckoutService();

    public ManagerPresentation(ConsoleIO io) {
        this.io = io;
    }

    public void run(User manager) {
        while (true) {
            System.out.println();
            System.out.println("========== Quan ly : He thong Quan ly Nha hang (0 = Dang xuat) ==========");
            System.out.println("Xin chao, " + manager.getUsername());
            System.out.println("Chon so chuc nang; 0 = dang xuat.");
            System.out.println("1. Quan ly thuc don (mon an / do uong)");
            System.out.println("2. Quan ly ban an");
            System.out.println("3. Thanh toan & hoa don (order OPEN — nhap ma order)");
            System.out.println("4. Quan ly nguoi dung (danh sach / tao dau bep / vo hieu hoa)");
            System.out.println("5. Duyet mon theo order (do an sau READY / do uong + kho)");
            System.out.println("6. Xem danh gia tu khach");
            System.out.println("7. Thong ke & bao cao (doanh thu PAID, top mon)");
            System.out.println("0. Dang xuat");
            int c = io.readIntInRange("Chon: ", 0, 7);
            if (c == 0) {
                return;
            }
            if (c == 1) {
                menuLoop();
            } else if (c == 2) {
                tableLoop();
            } else if (c == 3) {
                try {
                    managerCheckout();
                } catch (ServiceException e) {
                    System.out.println("Loi: " + e.getMessage());
                }
            } else if (c == 4) {
                new UserAdminPresentation(io).run(manager);
            } else if (c == 5) {
                new ManagerDishApprovalPresentation(io).run();
            } else if (c == 6) {
                new ManagerReviewPresentation(io).run();
            } else {
                new ManagerStatisticsPresentation(io).run();
            }
        }
    }

    private void menuLoop() {
        while (true) {
            System.out.println();
            System.out.println("----- Quan ly thuc don (0 = Quay lai menu Quan ly) -----");
            System.out.println("1. Hien thi tat ca mon");
            System.out.println("2. Them mon");
            System.out.println("3. Sua mon");
            System.out.println("4. Xoa mon (an khoi thuc don)");
            System.out.println("5. Tim mon theo ten");
            System.out.println("0. Quay lai");
            int c = io.readIntInRange("Chon: ", 0, 5);
            try {
                switch (c) {
                    case 0 -> {
                        return;
                    }
                    case 1 -> listAllItems();
                    case 2 -> addItem();
                    case 3 -> updateItem();
                    case 4 -> deleteItem();
                    case 5 -> searchItems();
                    default -> {
                    }
                }
            } catch (ServiceException e) {
                System.out.println("Loi: " + e.getMessage());
            }
        }
    }

    private void listAllItems() throws ServiceException {
        List<MenuItem> list = menuItemService.listAll();
        TablePrinter.printMenuItemsTable(list);
    }

    private void addItem() throws ServiceException {
        String name = io.readNonBlankLine("Ten mon: ");
        MenuItemType type = readItemType();
        var price = io.readPositiveBigDecimal("Gia (VND): ");
        Integer stock = null;
        if (type == MenuItemType.DRINK) {
            stock = io.readNonNegativeInt("So luong ton kho: ");
        }
        long id = menuItemService.add(name, type, price, stock);
        System.out.println("Them mon thanh cong. Id mon = " + id);
    }

    private void updateItem() throws ServiceException {
        long id = io.readLong("Id mon can sua: ");
        MenuItem cur = menuItemService.getById(id);
        System.out.println("Thong tin hien tai:");
        TablePrinter.printMenuItemsTable(List.of(cur));
        String name = io.readNonBlankLine("Ten mon moi: ");
        MenuItemType type = readItemType();
        var price = io.readPositiveBigDecimal("Gia moi (VND): ");
        Integer stock = null;
        if (type == MenuItemType.DRINK) {
            stock = io.readNonNegativeInt("Ton kho moi: ");
        }
        menuItemService.update(id, name, type, price, stock);
        System.out.println("Sua mon thanh cong.");
    }

    private void deleteItem() throws ServiceException {
        long id = io.readLong("Id mon can xoa: ");
        menuItemService.getById(id);
        if (!io.readYesNo("Ban co chac muon an mon nay khoi thuc don? (Y/N): ")) {
            System.out.println("Da huy.");
            return;
        }
        menuItemService.softDelete(id);
        System.out.println("Da an mon (soft delete).");
    }

    private void searchItems() throws ServiceException {
        String kw = io.readNonBlankLine("Nhap ten (tim tuong doi): ");
        List<MenuItem> list = menuItemService.search(kw);
        if (list.isEmpty()) {
            System.out.println("Khong tim thay mon nao.");
        } else {
            TablePrinter.printMenuItemsTable(list);
        }
    }

    private MenuItemType readItemType() {
        while (true) {
            System.out.println("Loai: 1 = Do an, 2 = Do uong");
            int t = io.readIntInRange("Chon loai: ", 1, 2);
            if (t == 1) {
                return MenuItemType.FOOD;
            }
            return MenuItemType.DRINK;
        }
    }

    private void tableLoop() {
        while (true) {
            System.out.println();
            System.out.println("----- Quan ly ban an (0 = Quay lai menu Quan ly) -----");
            System.out.println("1. Hien thi tat ca ban");
            System.out.println("2. Them ban");
            System.out.println("3. Sua ban");
            System.out.println("4. Xoa ban");
            System.out.println("5. Tim ban theo ma");
            System.out.println("0. Quay lai");
            int c = io.readIntInRange("Chon: ", 0, 5);
            try {
                switch (c) {
                    case 0 -> {
                        return;
                    }
                    case 1 -> listAllTables();
                    case 2 -> addTable();
                    case 3 -> updateTable();
                    case 4 -> deleteTable();
                    case 5 -> searchTables();
                    default -> {
                    }
                }
            } catch (ServiceException e) {
                System.out.println("Loi: " + e.getMessage());
            }
        }
    }

    private void listAllTables() throws ServiceException {
        TablePrinter.printDiningTablesTable(diningTableService.listAll());
    }

    private void addTable() throws ServiceException {
        String code = io.readNonBlankLine("Ma ban: ");
        int cap = io.readIntInRange("Suc chua (so cho, 1-500): ", 1, 500);
        long id = diningTableService.add(code, cap);
        System.out.println("Them ban thanh cong. Id ban = " + id);
    }

    private void updateTable() throws ServiceException {
        long id = io.readLong("Id ban can sua: ");
        var cur = diningTableService.getById(id);
        System.out.println("Hien tai: ma " + cur.getTableCode() + ", suc chua " + cur.getCapacity());
        String code = io.readNonBlankLine("Ma ban moi: ");
        int cap = io.readIntInRange("Suc chua moi (1-500): ", 1, 500);
        diningTableService.update(id, code, cap);
        System.out.println("Sua ban thanh cong.");
    }

    private void deleteTable() throws ServiceException {
        long id = io.readLong("Id ban can xoa: ");
        diningTableService.getById(id);
        if (!io.readYesNo("Xoa han ban nay khoi CSDL? (Y/N): ")) {
            System.out.println("Da huy.");
            return;
        }
        diningTableService.delete(id);
        System.out.println("Xoa ban thanh cong.");
    }

    private void searchTables() throws ServiceException {
        String kw = io.readNonBlankLine("Nhap ma ban (tim tuong doi): ");
        var list = diningTableService.searchByCode(kw);
        if (list.isEmpty()) {
            System.out.println("Khong tim thay ban nao.");
        } else {
            TablePrinter.printDiningTablesTable(list);
        }
    }

    private void managerCheckout() throws ServiceException {
        long orderId = io.readLong("Ma order OPEN can thanh toan: ");
        var preview = checkoutService.loadOpenOrderPreview(orderId);
        System.out.println("--- Chi tiet order #" + orderId + " ---");
        TablePrinter.printOrderLinesTable(preview.lines());
        System.out.printf("Tam tinh (bo qua mon da huy): %s%n",
                TablePrinter.formatMoney(TablePrinter.sumBillableSubtotal(preview.lines())));
        System.out.println("Quy uoc: chi thanh toan khi moi mon (tru da huy) da SERVED.");
        if (!io.readYesNo("Xac nhan thanh toan? (Y/N): ")) {
            System.out.println("Da huy.");
            return;
        }
        var inv = checkoutService.checkoutAsManager(orderId);
        TablePrinter.printCheckoutInvoice(inv);
        System.out.println("Da thanh toan va giai phong ban.");
    }
}