package com.restaurant.presentation;

import com.restaurant.service.ReportService;
import com.restaurant.service.ServiceException;
import com.restaurant.util.TablePrinter;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

/**
 * Thống kê & báo cáo (10): doanh thu PAID + top món.
 */
public class ManagerStatisticsPresentation {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE;

    private final ConsoleIO io;
    private final ReportService reportService = new ReportService();

    public ManagerStatisticsPresentation(ConsoleIO io) {
        this.io = io;
    }

    public void run() {
        while (true) {
            System.out.println();
            System.out.println("========== Thong ke & bao cao (0 = Quay lai menu Quan ly) ==========");
            System.out.println("Doanh thu lay tu orders PAID theo ngay thanh toan (checked_out_at).");
            System.out.println("Top mon: tong quantity / doanh thu tu chi tiet (bo CANCELLED), cung khoang ngay.");
            System.out.println("1. Doanh thu theo khoang ngay (tong + chi tiet theo ngay)");
            System.out.println("2. Doanh thu theo thang (nhap nam + thang)");
            System.out.println("3. Top mon ban chay (theo so luong)");
            System.out.println("4. Top mon ban chay (theo doanh thu dong)");
            System.out.println("0. Quay lai");
            int c = io.readIntInRange("Chon: ", 0, 4);
            if (c == 0) {
                return;
            }
            try {
                switch (c) {
                    case 1 -> revenueDateRange();
                    case 2 -> revenueMonth();
                    case 3 -> topByQuantity();
                    case 4 -> topByRevenue();
                    default -> {
                    }
                }
            } catch (ServiceException e) {
                System.out.println("Loi: " + e.getMessage());
            }
        }
    }

    private void revenueDateRange() throws ServiceException {
        LocalDate from = io.readLocalDateIso("Ngay bat dau");
        LocalDate to = io.readLocalDateIso("Ngay ket thuc");
        var total = reportService.totalRevenuePaidBetween(from, to);
        System.out.println("--- Tong doanh thu (PAID) " + from.format(ISO) + " -> " + to.format(ISO) + " ---");
        System.out.println(TablePrinter.formatMoney(total));
        var byDay = reportService.revenueByDayPaidBetween(from, to);
        TablePrinter.printRevenueByDayTable(byDay);
    }

    private void revenueMonth() throws ServiceException {
        int year = io.readIntInRange("Nam (vi du 2026): ", 2000, 2100);
        int month = io.readIntInRange("Thang (1-12): ", 1, 12);
        YearMonth ym = YearMonth.of(year, month);
        LocalDate[] b = reportService.monthBounds(ym);
        var total = reportService.totalRevenuePaidBetween(b[0], b[1]);
        System.out.println("--- Doanh thu thang " + month + "/" + year + " ---");
        System.out.println(TablePrinter.formatMoney(total));
        var byDay = reportService.revenueByDayPaidBetween(b[0], b[1]);
        TablePrinter.printRevenueByDayTable(byDay);
    }

    private void topByQuantity() throws ServiceException {
        LocalDate from = io.readLocalDateIso("Ngay bat dau");
        LocalDate to = io.readLocalDateIso("Ngay ket thuc");
        int n = io.readIntInRange("Top N mon (1-50, mac dinh nen dung 10): ", 1, 50);
        var rows = reportService.topDishesByQuantity(from, to, n);
        TablePrinter.printTopDishesTable(rows, "Top " + n + " mon (theo so luong) " + from + " -> " + to);
    }

    private void topByRevenue() throws ServiceException {
        LocalDate from = io.readLocalDateIso("Ngay bat dau");
        LocalDate to = io.readLocalDateIso("Ngay ket thuc");
        int n = io.readIntInRange("Top N mon (1-50): ", 1, 50);
        var rows = reportService.topDishesByRevenue(from, to, n);
        TablePrinter.printTopDishesTable(rows, "Top " + n + " mon (theo doanh thu) " + from + " -> " + to);
    }
}