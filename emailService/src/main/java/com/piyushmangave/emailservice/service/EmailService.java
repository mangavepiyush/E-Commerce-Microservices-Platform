package com.piyushmangave.emailservice.service;

import com.piyushmangave.emailservice.dtos.EmailDto;
import com.piyushmangave.emailservice.dtos.RetryDto;
import com.piyushmangave.emailservice.utils.EmailUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import javax.mail.Authenticator;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import java.util.Properties;

@Service
public class EmailService {

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Value("${spring.mail.password}")
    private String password;

    public void sendEmail(EmailDto emailDto) throws Exception {
        Properties props = new Properties();
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", "587");
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.debug", "true");

        Authenticator auth = new Authenticator() {
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(fromEmail, password);
            }
        };

        Session session = Session.getInstance(props, auth);
        session.setDebug(true);
        EmailUtil.sendEmail(session, emailDto.getTo(), emailDto.getSubject(), emailDto.getBody(), fromEmail);
//        throw new RuntimeException("Testing retry");
    }

    public void sendToDlq(String message, Exception exception) {
        try {
            String dlqMessage = String.format(
                    "{\"originalMessage\":\"%s\",\"error\":\"%s\",\"timestamp\":%d}",
                    message.replace("\"", "\\\""),
                    exception.getMessage().replace("\"", "\\\""),
                    System.currentTimeMillis()
            );
            kafkaTemplate.send("user_signedin-dlt", dlqMessage);
            System.out.println("Message sent to DLQ: " + dlqMessage);
        } catch (Exception e) {
            System.err.println("Failed to send message to DLQ: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void sendToRetry(String message, int retryCount) {
        try {

            RetryDto dto = new RetryDto();
            dto.setOriginalMessage(message);
            dto.setRetryCount(retryCount);
            dto.setTimestamp(System.currentTimeMillis());

            kafkaTemplate.send(
                    "user_signedin-retry",
                    objectMapper.writeValueAsString(dto)
            );
            System.out.println("Message sent to retry topic (Attempt " + retryCount + "): " + message);
        } catch (Exception e) {
            System.err.println("Failed to send message to retry topic: " + e.getMessage());
            e.printStackTrace();        }
    }
}
