package com.piyushmangave.paymentservice_backend.controllers;

import com.piyushmangave.paymentservice_backend.dtos.CreatePaymentLinkRequestDto;
import com.piyushmangave.paymentservice_backend.dtos.CreatePaymentLinkResponseDto;
import com.piyushmangave.paymentservice_backend.services.PaymentService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/payments")
public class PaymentController {
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }


    @PostMapping
    public CreatePaymentLinkResponseDto createPaymentLink(@RequestBody CreatePaymentLinkRequestDto request) {
        String url = paymentService.createPaymentLink(request.getName(), request.getOrderId(), request.getEmail(), request.getAmount());

        CreatePaymentLinkResponseDto response = new CreatePaymentLinkResponseDto();
        response.setUrl(url);

        return response;
    }

}
