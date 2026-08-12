package com.piyushmangave.paymentservice_backend.adapters.paymentgatewaysadapters;

import com.piyushmangave.paymentservice_backend.adapters.paymentgatewaysadapters.razorpay.RazorpayPaymentGatewayAdapter;

import org.springframework.stereotype.Service;

import java.util.Random;

@Service
public class PaymentGatewayStrategy {
//    private static Random random = new Random();
    private final RazorpayPaymentGatewayAdapter razorpayPaymentGatewayAdapter;


    public PaymentGatewayStrategy(RazorpayPaymentGatewayAdapter razorpayPaymentGatewayAdapter) {
        this.razorpayPaymentGatewayAdapter = razorpayPaymentGatewayAdapter;
    }

    public PaymentGatewayAdapter getPaymentGateway() {


        // int isEven = random.nextInt(100);

        return razorpayPaymentGatewayAdapter;
        // if (isEven % 2 == 0) {
        //     return new RazorpayPaymentGatewayAdapter();
        // } else {
        //     return new StripePaymentGatewayAdapter();
        // }
    }

}
