package com.campus.market.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

public class OrderNoUtil {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final AtomicInteger SEQ = new AtomicInteger(1);

    public static String generate() {
        String timestamp = LocalDateTime.now().format(FMT);
        int seq = SEQ.getAndIncrement();
        if (seq > 9999) {
            SEQ.set(1);
            seq = SEQ.getAndIncrement();
        }
        return timestamp + String.format("%04d", seq);
    }
}
