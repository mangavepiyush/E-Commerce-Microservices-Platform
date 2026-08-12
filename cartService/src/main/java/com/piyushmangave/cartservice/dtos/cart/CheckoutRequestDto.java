package com.piyushmangave.cartservice.dtos.cart;

import com.piyushmangave.cartservice.dtos.orders.ShippingAddressDto;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CheckoutRequestDto {
    private String customerName;
    private ShippingAddressDto shippingAddress;
}
