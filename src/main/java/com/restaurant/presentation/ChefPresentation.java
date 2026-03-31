package com.restaurant.presentation;

import com.restaurant.model.User;
import com.restaurant.service.ChefService;
import com.restaurant.service.ServiceException;
import com.restaurant.util.TablePrinter;

public class ChefPresentation {

    private final ConsoleIO io;
    private final ChefService chefService = new ChefService();

    public ChefPresentation(ConsoleIO io) {
        this.io = io;
    }

    public void run(User chef) {
        while (true) {
            System.out.println();
            System.out.println("========== Dau bep : " + chef.getUsername() + " (0 = Dang xuat) ==========");
            System.out.println("Xu ly mon theo hang doi bep; 0 = dang xuat.");
            System.out.println("1. Xem hang doi (PENDING / Dang nau / San sang)");
            System.out.println("2. Cap nhat trang thai mon (mot buoc: Cho→Nau→San sang→Phuc vu)");
            System.out.println("0. Dang xuat");
            int choice = io.readIntInRange("Chon: ", 0, 2);
            if (choice == 0) {
                return;
            }
            try {
                if (choice == 1) {
                    showQueue();
                } else {
                    advanceOneStep();
                }
            } catch (ServiceException e) {
                System.out.println("Lỗi: " + e.getMessage());
            }
        }
    }

    private void showQueue() throws ServiceException {
        var lines = chefService.listKitchenQueue();
        TablePrinter.printChefKitchenQueue(lines);
    }

    private void advanceOneStep() throws ServiceException {
        showQueue();
        long id = io.readLong("Nhap ID dòng (cot ID dong) can chuyen buoc tiep: ");
        chefService.advanceLineStatus(id);
        System.out.println("Da cap nhat trang thai thanh cong.");
    }
}
