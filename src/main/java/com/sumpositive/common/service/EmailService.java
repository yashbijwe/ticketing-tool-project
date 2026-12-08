package com.sumpositive.common.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    public void sendLoginCredentialsEmail(String toEmail, String fullName, String generatedPassword) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromEmail);
        message.setTo(toEmail);
        message.setSubject("SumPositive Invitation Accepted — Your Temporary Login Password");
        message.setText(
                "Hello " + fullName + ",\n\n" +
                "Your invitation has been accepted and your account is now active.\n\n" +
                "Login Email: " + toEmail + "\n" +
                "Temporary Password: " + generatedPassword + "\n\n" +
                "Please log in using these credentials and change your password immediately after logging in.\n\n" +
                "Regards,\n" +
                "SumPositive Team"
        );
        mailSender.send(message);
        log.info("Sent temporary login credentials email to {}", toEmail);
    }
}