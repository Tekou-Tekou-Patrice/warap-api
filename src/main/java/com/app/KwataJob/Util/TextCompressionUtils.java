package com.app.KwataJob.Util;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

public final class TextCompressionUtils {
    private static final String PREFIX = "CMP:";

    private TextCompressionUtils() {
    }

    public static String compress(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        if (value.startsWith(PREFIX)) {
            return value;
        }
        try (ByteArrayOutputStream buffer = new ByteArrayOutputStream();
             DeflaterOutputStream output = new DeflaterOutputStream(buffer, new Deflater(Deflater.BEST_COMPRESSION))) {
            output.write(value.getBytes(StandardCharsets.UTF_8));
            output.finish();
            return PREFIX + Base64.getEncoder().encodeToString(buffer.toByteArray());
        } catch (Exception e) {
            return value;
        }
    }

    public static String decompress(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        if (!value.startsWith(PREFIX)) {
            return value;
        }
        try {
            byte[] decoded = Base64.getDecoder().decode(value.substring(PREFIX.length()));
            try (ByteArrayInputStream input = new ByteArrayInputStream(decoded);
                 InflaterInputStream inflater = new InflaterInputStream(input)) {
                return new String(inflater.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            return value;
        }
    }
}
