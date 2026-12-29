package com.app.KwataJob;

import com.app.KwataJob.Service.VideoDurationValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class VideoDurationValidatorTests {
    @TempDir
    Path tempDir;

    @Test
    void acceptsVideoOfExactlyOneMinute() throws IOException {
        Path file = writeVideoFile(60);

        assertDoesNotThrow(() -> validator().validateFile(file));
    }

    @Test
    void rejectsVideoLongerThanOneMinute() throws IOException {
        Path file = writeVideoFile(61);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> validator().validateFile(file));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Une vidéo publiée ne peut pas dépasser 1 minute", exception.getReason());
    }

    @Test
    void acceptsCompanyVideoOfExactlyTwoMinutes() throws IOException {
        Path file = writeVideoFile(120);

        assertDoesNotThrow(() -> validator().validateFile(file, 120));
    }

    @Test
    void rejectsCompanyVideoLongerThanTwoMinutes() throws IOException {
        Path file = writeVideoFile(121);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> validator().validateFile(file, 120));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals(
                "Une vidéo publiée ne peut pas dépasser 2 minutes",
                exception.getReason());
    }

    @Test
    void rejectsVideoWithoutReadableMp4Duration() throws IOException {
        Path file = tempDir.resolve("invalid.mp4");
        Files.write(file, new byte[]{1, 2, 3, 4});

        assertThrows(ResponseStatusException.class,
                () -> validator().validateFile(file));
    }

    @Test
    void keepsVideoUnderOneMinuteUnchanged() throws IOException {
        Path file = writeVideoFile(45);

        assertEquals(file, validator().trimIfNeeded(file));
    }

    @Test
    void reportsMissingFfmpegWhenLongVideoNeedsTrimming() throws IOException {
        Path file = writeVideoFile(61);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> new VideoDurationValidator(tempDir.toString(), "missing-ffmpeg-test-command")
                        .trimIfNeeded(file));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatusCode());
        assertTrue(Files.exists(file));
    }

    private Path writeVideoFile(int durationSeconds) throws IOException {
        ByteArrayOutputStream movieHeader = new ByteArrayOutputStream();
        try (DataOutputStream output = new DataOutputStream(movieHeader)) {
            output.writeByte(0);
            output.write(new byte[3]);
            output.writeInt(0);
            output.writeInt(0);
            output.writeInt(1000);
            output.writeInt(durationSeconds * 1000);
            output.write(new byte[80]);
        }
        byte[] mvhd = box("mvhd", movieHeader.toByteArray());
        byte[] moov = box("moov", mvhd);
        Path file = tempDir.resolve("video.mp4");
        Files.write(file, moov);
        return file;
    }

    private VideoDurationValidator validator() {
        return new VideoDurationValidator(tempDir.toString(), "ffmpeg");
    }

    private byte[] box(String type, byte[] contents) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream output = new DataOutputStream(bytes)) {
            output.writeInt(contents.length + 8);
            output.writeBytes(type);
            output.write(contents);
        }
        return bytes.toByteArray();
    }
}
