package com.promoit.otp.delivery;

import com.promoit.otp.domain.DeliveryChannel;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

/**
 * Записывает сообщения доставки OTP в файл с дописыванием в конец.
 */
public class FileOtpDelivery implements OtpDelivery {
    private final DeliveryChannel channel;
    private final Path outboxFile;

    public FileOtpDelivery(DeliveryChannel channel, Path outboxFile) {
        this.channel = channel;
        this.outboxFile = outboxFile;
    }

    @Override
    public DeliveryChannel channel() {
        return channel;
    }

    @Override
    public void deliver(String destination, String message) {
        try {
            Files.createDirectories(outboxFile.getParent());
            String line = "[" + Instant.now() + "][" + channel + "][" + destination + "] " + message + System.lineSeparator();
            Files.writeString(outboxFile, line, StandardCharsets.UTF_8,
                    Files.exists(outboxFile) ? java.nio.file.StandardOpenOption.APPEND : java.nio.file.StandardOpenOption.CREATE);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to write OTP delivery file", e);
        }
    }
}
