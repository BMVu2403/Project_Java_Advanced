package com.restaurant.presentation;

import com.restaurant.service.ReviewService;
import com.restaurant.service.ServiceException;
import com.restaurant.util.TablePrinter;

/** Xem tổng hợp đánh giá (09). */
public class ManagerReviewPresentation {

    private final ConsoleIO io;
    private final ReviewService reviewService = new ReviewService();

    public ManagerReviewPresentation(ConsoleIO io) {
        this.io = io;
    }

    public void run() {
        while (true) {
            System.out.println();
            System.out.println("----- Danh gia tu khach (0 = Quay lai menu Quan ly) -----");
            System.out.println("1. Xem tat ca danh gia (moi nhat truoc)");
            System.out.println("0. Quay lai");
            int c = io.readIntInRange("Chon: ", 0, 1);
            if (c == 0) {
                return;
            }
            try {
                var list = reviewService.listAllReviewsForManager();
                TablePrinter.printReviewsTable(list);
            } catch (ServiceException e) {
                System.out.println("Loi: " + e.getMessage());
            }
        }
    }
}