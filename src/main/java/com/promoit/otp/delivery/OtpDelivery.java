package com.promoit.otp.delivery;

import com.promoit.otp.domain.DeliveryChannel;

public interface OtpDelivery {
    DeliveryChannel channel();

    void deliver(String destination, String message);
}

