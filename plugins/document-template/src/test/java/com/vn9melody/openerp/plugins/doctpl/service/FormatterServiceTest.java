package com.vn9melody.openerp.plugins.doctpl.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class FormatterServiceTest {

    private final FormatterService formatter = new FormatterService();

    @Test
    void readsVietnameseNumberToWords() {
        assertEquals("Không", formatter.num2wordsVi(0));
        assertEquals("Mười lăm", formatter.num2wordsVi(15));
        assertEquals("Một trăm linh năm", formatter.num2wordsVi(105));
        assertEquals("Một triệu hai trăm ba mươi bốn nghìn năm trăm sáu mươi bảy",
                formatter.num2wordsVi(1_234_567));
        assertEquals("Hai mươi lăm triệu đồng", formatter.num2wordsVi(25_000_000) + " đồng");
    }

    @Test
    void readsEnglishNumberToWords() {
        assertEquals("zero", formatter.num2wordsEn(0));
        assertEquals("twenty-one", formatter.num2wordsEn(21));
        assertEquals("one thousand two hundred and thirty-four", formatter.num2wordsEn(1234));
    }

    @Test
    void formatsCurrencyAndDates() {
        assertEquals("25.000.000", formatter.currency(new BigDecimal("25000000")));
        assertEquals("01/03/2024", formatter.date("2024-03-01"));
        assertEquals("1,5 MB", formatter.bytes(1572864));
    }

    @Test
    void formatsVietQrUrl() {
        String url = formatter.vietQr("bank=970436&account=0123456789&amount=250000&content=HD001");
        assertEquals("https://img.vietqr.io/image/970436-0123456789-compact2.png?amount=250000&addInfo=HD001", url);
    }
}
