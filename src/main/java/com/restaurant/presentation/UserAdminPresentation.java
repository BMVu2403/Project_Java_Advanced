package com.restaurant.presentation;

import com.restaurant.model.User;
import com.restaurant.service.ServiceException;
import com.restaurant.service.UserAdminService;
import com.restaurant.util.TablePrinter;

public class UserAdminPresentation {

    private final ConsoleIO io;
    private final UserAdminService userAdminService = new UserAdminService();

    public UserAdminPresentation(ConsoleIO io) {
        this.io = io;
    }

    public void run(User manager) {
        while (true) {
            System.out.println();
            System.out.println("----- Quan ly nguoi dung (0 = Quay lai menu Quan ly) -----");
            System.out.println("1. Liet ke nguoi dung");
            System.out.println("2. Tao tai khoan dau bep (CHEF)");
            System.out.println("3. Vo hieu hoa tai khoan");
            System.out.println("0. Quay lai");
            int c = io.readIntInRange("Chon: ", 0, 3);
            try {
                switch (c) {
                    case 0 -> {
                        return;
                    }
                    case 1 -> listUsers();
                    case 2 -> createChef();
                    case 3 -> deactivateUser(manager.getId());
                    default -> {
                    }
                }
            } catch (ServiceException e) {
                System.out.println("Loi: " + e.getMessage());
            }
        }
    }

    private void listUsers() throws ServiceException {
        var list = userAdminService.listUsers();
        TablePrinter.printUsersAdminTable(list);
    }

    private void createChef() throws ServiceException {
        System.out.println("Tao tai khoan dau bep (quy tac ten/mat khau giong dang ky khach).");
        String username = io.readNonBlankLine("Ten dang nhap (3-100 ky tu, chu/so/_): ");
        String password = io.readNonBlankLine("Mat khau (6-128 ky tu): ");
        String confirm = io.readNonBlankLine("Nhap lai mat khau: ");
        long id = userAdminService.createChef(username, password, confirm);
        System.out.println("Da tao dau bep. Id user = " + id);
    }

    private void deactivateUser(long actingManagerId) throws ServiceException {
        var list = userAdminService.listUsers();
        TablePrinter.printUsersAdminTable(list);
        long targetId = io.readLong("Nhap id nguoi dung can vo hieu hoa: ");
        if (!io.readYesNo("Xac nhan vo hieu hoa user id " + targetId + "? (Y/N): ")) {
            System.out.println("Da huy.");
            return;
        }
        userAdminService.deactivateUser(actingManagerId, targetId);
        System.out.println("Da vo hieu hoa tai khoan.");
    }
}