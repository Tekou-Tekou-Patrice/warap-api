package com.app.KwataJob.Service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

@Service
public class VideoDurationValidator {
    private static final Logger LOGGER = Logger.getLogger(VideoDurationValidator.class.getName());
    private static final long DEFAULT_MAX_DURATION_SECONDS = 60;
    private final Path uploadDirectory;
    private final String ffmpegPath;

    public VideoDurationValidator(@Value("${kwatajob.upload-dir:uploads}") String uploadDir,
                                  @Value("${kwatajob.ffmpeg-path:ffmpeg}") String ffmpegPath) {
        this.uploadDirectory = Path.of(uploadDir).toAbsolutePath().normalize();
        this.ffmpegPath = ffmpegPath;
    }

    public void validateFile(Path file) {
        validateFile(file, DEFAULT_MAX_DURATION_SECONDS);
    }

    public void validateFile(Path file, long maxDurationSeconds) {
        long duration = readDuration(file);
        if (duration > maxDurationSeconds) {
            long maxMinutes = maxDurationSeconds / 60;
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Une vidéo publiée ne peut pas dépasser " + maxMinutes
                            + (maxMinutes == 1 ? " minute" : " minutes"));
        }
    }

    public Path trimIfNeeded(Path file) {
        return trimIfNeeded(file, DEFAULT_MAX_DURATION_SECONDS);
    }

    public Path trimIfNeeded(Path file, long maxDurationSeconds) {
        if (readDuration(file) <= maxDurationSeconds) return file;

        Path trimmedFile = file.resolveSibling(file.getFileName() + ".trimmed.mp4");
        Path logFile = null;
        boolean completed = false;
        try {
            Files.deleteIfExists(trimmedFile);
            logFile = Files.createTempFile(uploadDirectory, "ffmpeg-", ".log");
            Process process = new ProcessBuilder(
                    ffmpegPath, "-hide_banner", "-loglevel", "error", "-y",
                    "-i", file.toString(),
                    "-t", Long.toString(maxDurationSeconds),
                    "-map", "0:v:0", "-map", "0:a?",
                    "-c:v", "libx264", "-preset", "veryfast", "-crf", "23",
                    "-c:a", "aac", "-b:a", "128k",
                    "-movflags", "+faststart",
                    trimmedFile.toString())
                    .redirectErrorStream(true)
                    .redirectOutput(logFile.toFile())
                    .start();
            if (!process.waitFor(5, TimeUnit.MINUTES)) {
                process.destroyForcibly();
                throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT,
                        "Le découpage vidéo a dépassé le délai autorisé");
            }
            if (process.exitValue() != 0 || !Files.isRegularFile(trimmedFile)
                    || Files.size(trimmedFile) == 0) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "Impossible de découper cette vidéo. Vérifiez qu'elle est lisible et réessayez.");
            }
            validateFile(trimmedFile, maxDurationSeconds);
            completed = true;
            return trimmedFile;
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Le découpage automatique est indisponible. FFmpeg doit être installé sur le serveur.", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Le découpage vidéo a été interrompu", exception);
        } finally {
            try {
                if (logFile != null) Files.deleteIfExists(logFile);
            } catch (IOException exception) {
                LOGGER.log(Level.WARNING, "Impossible de supprimer le journal temporaire FFmpeg", exception);
            }
            if (!completed) {
                try {
                    Files.deleteIfExists(trimmedFile);
                } catch (IOException exception) {
                    LOGGER.log(Level.WARNING, "Impossible de supprimer la vidéo temporaire découpée", exception);
                }
            }
        }
    }

    public void validatePublicationUrl(String mediaUrl) {
        validatePublicationUrl(mediaUrl, false);
    }

    public void validatePublicationUrl(String mediaUrl, boolean companyPublisher) {
        if (mediaUrl == null || !mediaUrl.startsWith("/uploads/")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Publiez d'abord la vidéo avec le formulaire d'envoi de média");
        }
        Path file = uploadDirectory.resolve(mediaUrl.substring("/uploads/".length())).normalize();
        if (!file.startsWith(uploadDirectory) || !java.nio.file.Files.isRegularFile(file)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fichier vidéo introuvable");
        }
        validateFile(file, companyPublisher ? 120 : DEFAULT_MAX_DURATION_SECONDS);
    }

    private long readDuration(Path file) {
        try (RandomAccessFile input = new RandomAccessFile(file.toFile(), "r")) {
            long duration = findDuration(input, 0, input.length(), 0);
            if (duration < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La durée de cette vidéo ne peut pas être vérifiée; utilisez un fichier MP4 ou MOV valide");
            }
            return duration;
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Impossible de lire les informations de durée de la vidéo", exception);
        }
    }

    private long findDuration(RandomAccessFile input, long start, long end, int depth) throws IOException {
        if (depth > 8) return -1;
        long position = start;
        while (position + 8 <= end) {
            input.seek(position);
            long size = Integer.toUnsignedLong(input.readInt());
            byte[] typeBytes = new byte[4];
            input.readFully(typeBytes);
            String type = new String(typeBytes, java.nio.charset.StandardCharsets.US_ASCII);
            long headerSize = 8;
            if (size == 1) {
                size = input.readLong();
                headerSize = 16;
            } else if (size == 0) {
                size = end - position;
            }
            if (size < headerSize || size > end - position) return -1;
            long payloadStart = position + headerSize;
            long boxEnd = position + size;
            if ("mvhd".equals(type)) return readMovieDuration(input, payloadStart, boxEnd);
            if ("moov".equals(type)) {
                long duration = findDuration(input, payloadStart, boxEnd, depth + 1);
                if (duration >= 0) return duration;
            }
            position = boxEnd;
        }
        return -1;
    }

    private long readMovieDuration(RandomAccessFile input, long payloadStart, long boxEnd) throws IOException {
        input.seek(payloadStart);
        int version = input.readUnsignedByte();
        input.skipBytes(3);
        long timeScale;
        long duration;
        if (version == 0) {
            input.skipBytes(8);
            timeScale = Integer.toUnsignedLong(input.readInt());
            duration = Integer.toUnsignedLong(input.readInt());
        } else if (version == 1) {
            input.skipBytes(16);
            timeScale = Integer.toUnsignedLong(input.readInt());
            duration = input.readLong();
        } else {
            return -1;
        }
        if (timeScale <= 0 || duration <= 0 || input.getFilePointer() > boxEnd) return -1;
        return duration / timeScale + (duration % timeScale == 0 ? 0 : 1);
    }
}
