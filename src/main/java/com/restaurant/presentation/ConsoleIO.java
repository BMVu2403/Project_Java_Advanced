package com.restaurant.presentation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

/**
 * Đọc nhập console: luôn thông báo tiếng Việt rõ ràng, không để crash khi nhập sai kiểu.
 */
public class ConsoleIO {

    private final Scanner scanner;

    public ConsoleIO(Scanner scanner) {
        this.scanner = scanner;
    }

    public String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine();
    }

    /**
     * Chuỗi không rỗng sau trim (lặp lại cho đến khi hợp lệ).
     */
    public String readNonBlankLine(String prompt) {
        while (true) {
            String s = readLine(prompt).trim();
            if (!s.isEmpty()) {
                return s;
            }
            System.out.println("Khong duoc de trong hoac chi nhap khoang trang.");
        }
    }

    public long readLong(String prompt) {
        while (true) {
            String s = readLine(prompt).trim();
            if (s.isEmpty()) {
                System.out.println("Khong duoc de trong. Vui long nhap so nguyen.");
                continue;
            }
            try {
                return Long.parseLong(s);
            } catch (NumberFormatException e) {
                System.out.println("Khong phai so nguyên hop le. Vi du: 1, 42, 100.");
            }
        }
    }

    public int readIntInRange(String prompt, int min, int max) {
        while (true) {
            String s = readLine(prompt).trim();
            if (s.isEmpty()) {
                System.out.println("Khong duoc de trong. Nhap mot so trong khoang " + min + " – " + max + ".");
                continue;
            }
            try {
                int v = Integer.parseInt(s);
                if (v >= min && v <= max) {
                    return v;
                }
                System.out.println("So phai tu " + min + " den " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("Khong phai so nguyen. Nhap lai (chi chu so, khong go chu).");
            }
        }
    }

    public BigDecimal readPositiveBigDecimal(String prompt) {
        while (true) {
            String s = readLine(prompt).trim();
            if (s.isEmpty()) {
                System.out.println("Gia khong duoc de trong.");
                continue;
            }
            s = s.replace(',', '.');
            try {
                BigDecimal b = new BigDecimal(s);
                if (b.compareTo(BigDecimal.ZERO) <= 0) {
                    System.out.println("Gia phai lon hon 0.");
                    continue;
                }
                return b;
            } catch (NumberFormatException e) {
                System.out.println("Gia khong hop le. Chi nhap so (vi du 50000 hoac 35000.5).");
            }
        }
    }

    public int readNonNegativeInt(String prompt) {
        while (true) {
            String s = readLine(prompt).trim();
            if (s.isEmpty()) {
                System.out.println("Khong duoc de trong.");
                continue;
            }
            try {
                int v = Integer.parseInt(s);
                if (v >= 0) {
                    return v;
                }
                System.out.println("So phai >= 0.");
            } catch (NumberFormatException e) {
                System.out.println("Vui long nhap so nguyen (0, 1, 2, …).");
            }
        }
    }

    /** Ngày ISO: yyyy-MM-dd (dùng báo cáo / thống kê). */
    public LocalDate readLocalDateIso(String prompt) {
        DateTimeFormatter f = DateTimeFormatter.ISO_LOCAL_DATE;
        while (true) {
            String s = readNonBlankLine(prompt + " (yyyy-MM-dd): ").trim();
            try {
                return LocalDate.parse(s, f);
            } catch (DateTimeParseException e) {
                System.out.println("Khong dung dinh dang. Vi du: 2026-03-01");
            }
        }
    }

    public boolean readYesNo(String prompt) {
        while (true) {
            String s = readLine(prompt).trim().toLowerCase();
            if (s.isEmpty()) {
                System.out.println("Vui long tra loi Y (co) hoac N (khong).");
                continue;
            }
            if (s.equals("y") || s.equals("c") || s.equals("co") || s.equals("co")) {
                return true;
            }
            if (s.equals("n") || s.equals("k") || s.equals("khong") || s.equals("khong")) {
                return false;
            }
            System.out.println("Nhap Y/C (co) hoac N/K (khong).");
        }
    }
}
