package com.emailservice.service;

import com.emailservice.dto.EmailRequest;
import com.emailservice.dto.OrderCreatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OrderEventConsumer {

    private final EmailService emailService;

    @KafkaListener(
            topics = "order-created",
            groupId = "email-service-group"
    )
    public void consumeOrderCreatedEvent(OrderCreatedEvent event) {

        System.out.println("Order Created Event Received!");
        System.out.println("Order ID: " + event.getOrderId());
        System.out.println("Customer Email: " + event.getEmail());
        System.out.println("Product ID: " + event.getProductId());
        System.out.println("Quantity: " + event.getQuantity());
        System.out.println("Total Price: " + event.getTotalPrice());
        System.out.println("Order Status: " + event.getStatus());

        EmailRequest email = new EmailRequest();

        email.setTo(event.getEmail());
        email.setSubject("Order Confirmation - Order #" + event.getOrderId());
        email.setBody(
                "Hello,\n\n" +
                        "Your order has been placed successfully!\n\n" +
                        "Order ID: " + event.getOrderId() + "\n" +
                        "Product ID: " + event.getProductId() + "\n" +
                        "Quantity: " + event.getQuantity() + "\n" +
                        "Total Price: " + event.getTotalPrice() + "\n" +
                        "Order Status: " + event.getStatus() + "\n\n" +
                        "Thank you for shopping with us!"
        );

        emailService.sendEmail(email);
        System.out.println("Order Confirmation Email Sent Successfully!");
    }
}