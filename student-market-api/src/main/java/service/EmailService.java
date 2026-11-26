
package com.studentmarket.api.service;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendOtpEmail(String toEmail, String otp) {

        SimpleMailMessage message = new SimpleMailMessage();

        message.setTo(toEmail);
        message.setSubject("Ma xac thuc OTP - Student Market");

        message.setText(
                "Xin chao!\n\n" +
                        "Ma OTP dat lai mat khau Student Market cua ban la: "
                        + otp + "\n\n" +
                        "Ma OTP co hieu luc trong 5 phut.\n" +
                        "Vui long khong chia se ma nay voi nguoi khac.\n\n" +
                        "Student Market"
        );

        mailSender.send(message);
    }
}
