package dz.estin.master.notification;

import dz.estin.master.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final JavaMailSender mailSender;
    private final TaskExecutor executor;
    private final AppProperties properties;

    public MailService(JavaMailSender mailSender,
                       @Qualifier("applicationTaskExecutor") TaskExecutor executor,
                       AppProperties properties) {
        this.mailSender = mailSender;
        this.executor = executor;
        this.properties = properties;
    }

    public void sendAfterCommit(String to, String subject, String body) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    dispatch(to, subject, body);
                }
            });
        } else {
            dispatch(to, subject, body);
        }
    }

    private void dispatch(String to, String subject, String body) {
        executor.execute(() -> send(to, subject, body));
    }

    private void send(String to, String subject, String body) {
        if (!properties.mail().enabled()) {
            log.info("Mail delivery disabled (dev). To: {} | Subject: {}\n{}", to, subject, body);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(properties.mail().from());
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
        } catch (MailException ex) {
            log.warn("Mail delivery failed for subject '{}': {}", subject, ex.getClass().getSimpleName());
        }
    }
}
