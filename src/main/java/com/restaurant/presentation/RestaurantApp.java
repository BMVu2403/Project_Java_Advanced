package com.restaurant.presentation;

import com.restaurant.model.User;
import com.restaurant.service.AuthService;
import com.restaurant.service.ServiceException;

import java.util.Scanner;

public class RestaurantApp {

    private final ConsoleIO io;
    private final AuthService authService = new AuthService();

    public RestaurantApp(Scanner scanner) {
        this.io = new ConsoleIO(scanner);
    }

    public void run() {
        try {
            runInternal();
        } catch (Exception e) {
            System.out.println();
            System.out.println("Da xay ra loi he thong. Vui long kiem tra ket noi CSDL va thu lai.");
        }
    }

    private void runInternal() {
        System.out.println("╔════════════════════════════════════════╗");
        System.out.println("║   HE THONG QUAN LY NHA HANG (Console)  ║");
        System.out.println("╚════════════════════════════════════════╝");
        while (true) {
            System.out.println();
            System.out.println("---------- Menu chinh (0 = thoat) ----------");
            System.out.println("1. Dang nhap");
            System.out.println("2. Dang ky tai khoan khach hang");
            System.out.println("0. Thoat chuong trinh");
            int choice = io.readIntInRange("Chon: ", 0, 2);
            if (choice == 0) {
                System.out.println("Tam biet.");
                return;
            }
            if (choice == 2) {
                registerCustomer();
                continue;
            }
            User user = loginLoop();
            if (user == null) {
                continue;
            }
            RoleRouter.openDashboard(io, user);
        }
    }

    /**
     * @return user đăng nhập thành công; {@code null} nếu người dùng quay lại menu
     *         chính.
     */
    private User loginLoop() {
        while (true) {
            System.out.println();
            System.out.println("---------- Dang nhap ----------");
            System.out.println("(Nhap 0 lam ten dang nhap de quay lai)");
            String username = io.readLine("Ten dang nhap: ").trim();
            if ("0".equals(username)) {
                return null;
            }
            String password = io.readLine("Mat khau: ");
            try {
                User u = authService.login(username, password);
                System.out.println("Dang nhap thanh cong.");
                return u;
            } catch (ServiceException e) {
                System.out.println(e.getMessage());
                System.out.println("Vui long thu lai.");
            }
        }
    }

    private void registerCustomer() {
        System.out.println();
        System.out.println("---------- Dang ky khach hang ----------");
        try {
            String username = io.readNonBlankLine("Ten dang nhap (3-100 ky tu, chu/so/_): ");
            String password = io.readNonBlankLine("Mat khau (6-128 ky tu): ");
            String confirm = io.readNonBlankLine("Nhap lai mat khau: ");
            authService.registerCustomer(username, password, confirm);
            System.out.println("Dang ky thanh cong. Ban co the dang nhap voi tai khoan vua tao.");
        } catch (ServiceException e) {
            System.out.println("Loi: " + e.getMessage());
        }
    }

}