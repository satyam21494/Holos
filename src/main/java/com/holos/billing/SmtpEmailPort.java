package com.holos.billing;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * Real email delivery via {@code spring-boot-starter-mail}'s {@link JavaMailSender}, itself
 * configured from {@code spring.mail.host}/{@code port}/{@code username}/{@code password} --
 * Spring Boot's own mail auto-configuration, not a bean this class defines. Disabled by default
 * like every other real provider adapter in this codebase ({@code agent.provider.email=smtp}).
 */
@Component
@ConditionalOnProperty(name = "agent.provider.email", havingValue = "smtp")
@EnableConfigurationProperties(EmailProperties.class)
public class SmtpEmailPort implements EmailPort {

    private final JavaMailSender mailSender;
    private final EmailProperties properties;

    public SmtpEmailPort(JavaMailSender mailSender, EmailProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    @Override
    public void send(String to, String subject, String bodyText, EmailAttachment attachment) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, attachment != null);
            helper.setTo(to);
            helper.setFrom(properties.getFromAddress());
            helper.setSubject(subject);
            helper.setText(bodyText);
            if (attachment != null) {
                helper.addAttachment(attachment.filename(),
                        new ByteArrayResource(attachment.content()), attachment.contentType());
            }
            mailSender.send(message);
        } catch (MessagingException ex) {
            throw new EmailDeliveryException("Failed to send email to " + to, ex);
        }
    }
}
