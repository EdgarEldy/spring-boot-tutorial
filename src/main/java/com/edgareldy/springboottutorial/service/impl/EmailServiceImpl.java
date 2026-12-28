package com.edgareldy.springboottutorial.service.impl;

import com.edgareldy.springboottutorial.entity.user.AppUser;
import com.edgareldy.springboottutorial.service.EmailService;
import com.edgareldy.springboottutorial.email.EmailTemplateName;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.util.Locale;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.springframework.mail.javamail.MimeMessageHelper.MULTIPART_MODE_MIXED;

/**
 * Default {@link EmailService} implementation using {@link JavaMailSender} and
 * {@link SpringTemplateEngine} to render HTML email bodies from Thymeleaf
 * templates located in {@code src/main/resources/templates/}. Template names
 * are resolved via {@link EmailTemplateName} to avoid hardcoded strings in
 * the service methods. Each method is annotated
 * {@code @Async("emailTaskExecutor")} so the SMTP call runs on the dedicated
 * pool declared in {@code AsyncConfig}, never on the HTTP request thread.
 * Email links target the Angular frontend ({@code app.frontend-url}) so the
 * user lands on the correct UI page before the token is submitted to the API.
 * <p>
 * Created edgar.muhamyangabo on 10/30/26
 * Author : edgar.muhamyangabo
 * Date : 10/30/26
 * Project : spring-boot-tutorial
 */
@Service
// The send is attempted again when the SMTP server cannot be reached. The retry runs
// inside the @Async thread, so the caller never waits for it.
@Retryable(retryFor = MailException.class,
        maxAttemptsExpression = "${app.mail.retry.max-attempts:3}",
        backoff = @Backoff(delayExpression = "${app.mail.retry.delay-ms:2000}", multiplier = 2))
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);

    private final JavaMailSender mailSender;
    private final SpringTemplateEngine templateEngine;
    private final String frontendUrl;
    private final String fromAddress;

    public EmailServiceImpl(JavaMailSender mailSender,
                            SpringTemplateEngine templateEngine,
                            @Value("${app.frontend-url}") String frontendUrl,
                            @Value("${app.mail.from}") String fromAddress) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
        this.frontendUrl = frontendUrl;
        this.fromAddress = fromAddress;
    }

    @Override
    @Async("emailTaskExecutor")
    public void sendActivationEmail(AppUser user, String otp) {
        Context context = new Context(Locale.ENGLISH);
        context.setVariable("username", user.getUsername());
        context.setVariable("activationToken", otp);
        String html = templateEngine.process(EmailTemplateName.ACTIVATE_ACCOUNT.getName(), context);
        sendEmail(user.getEmail(), "Activate your account", html);
    }

    @Override
    @Async("emailTaskExecutor")
    public void sendPasswordResetEmail(AppUser user, String token) {
        String link = frontendUrl + "/auth/reset-password?token=" + token;
        Context context = new Context(Locale.ENGLISH);
        context.setVariable("username", user.getUsername());
        context.setVariable("resetLink", link);
        String html = templateEngine.process(EmailTemplateName.RESET_PASSWORD.getName(), context);
        sendEmail(user.getEmail(), "Reset your password", html);
    }

    @Override
    @Async("emailTaskExecutor")
    public void sendPasswordResetOtpEmail(AppUser user, String otp) {
        Context context = new Context(Locale.ENGLISH);
        context.setVariable("username", user.getUsername());
        context.setVariable("resetOtp", otp);
        String html = templateEngine.process(EmailTemplateName.RESET_PASSWORD_OTP.getName(), context);
        sendEmail(user.getEmail(), "Reset your password", html);
    }

    private void sendEmail(String to, String subject, String html) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    mimeMessage,
                    MULTIPART_MODE_MIXED,
                    UTF_8.name()
            );
            helper.setFrom(fromAddress);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(mimeMessage);
            log.info("Sent email with subject '{}'", subject);
        } catch (MessagingException e) {
            log.error("Failed to build email with subject '{}'", subject, e);
        }
    }
}
