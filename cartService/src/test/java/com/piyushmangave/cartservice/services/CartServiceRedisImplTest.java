package com.piyushmangave.cartservice.services;

import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;

import java.math.BigDecimal;

import com.piyushmangave.cartservice.dtos.cart.CheckoutRequestDto;
import com.piyushmangave.cartservice.dtos.cart.CheckoutResponseDto;
import com.piyushmangave.cartservice.dtos.orders.CreateOrderResponseDto;
import com.piyushmangave.cartservice.dtos.orders.ShippingAddressDto;
import com.piyushmangave.cartservice.dtos.products.GetProductDto;
import com.piyushmangave.cartservice.dtos.products.GetProductResponseDto;
import com.piyushmangave.cartservice.models.Cart;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class CartServiceRedisImplTest {

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private HashOperations<String, Object, Object> hashOperations;

    @Mock
    private RestTemplate restTemplate;

    private CartServiceRedisImpl cartService;
    private Map<String, Map<Object, Object>> redisData;

    @BeforeEach
    void setUp() {
        cartService = new CartServiceRedisImpl(redisTemplate, restTemplate);
        redisData = new HashMap<>();

        when(redisTemplate.opsForHash()).thenReturn(hashOperations);

        when(hashOperations.entries(anyString())).thenAnswer(invocation -> {
            String key = invocation.getArgument(0);
            return new HashMap<>(redisData.getOrDefault(key, new HashMap<>()));
        });

        when(hashOperations.get(anyString(), any())).thenAnswer(invocation -> {
            String key = invocation.getArgument(0);
            Object field = invocation.getArgument(1);
            return redisData.getOrDefault(key, new HashMap<>()).get(field);
        });

        doAnswer(invocation -> {
            String key = invocation.getArgument(0);
            Object field = invocation.getArgument(1);
            Object value = invocation.getArgument(2);

            redisData.computeIfAbsent(key, ignored -> new HashMap<>()).put(field, value);
            return null;
        }).when(hashOperations).put(anyString(), any(), any());

        doAnswer(invocation -> {
            String key = invocation.getArgument(0);
            Object field = invocation.getArgument(1);
            Map<Object, Object> fieldMap = redisData.get(key);
            if (fieldMap != null) {
                fieldMap.remove(field);
            }
            return 1L;
        }).when(hashOperations).delete(anyString(), any());

        when(redisTemplate.delete(anyString())).thenAnswer(invocation -> {
            String key = invocation.getArgument(0);
            return redisData.remove(key) != null;
        });
    }

    @Test
    void addNewProductItemAdded() {
        mockProductValidation(100L);

        Cart cart = cartService.addItem(1L, 100L, 2, "Bearer token");

        assertEquals(1L, cart.getUserId());
        assertEquals(1, cart.getItems().size());
        assertEquals(100L, cart.getItems().getFirst().getProductId());
        assertEquals(2, cart.getItems().getFirst().getQuantity());
    }

    @Test
    void addSameProductAgainQuantityIncreases() {
        mockProductValidation(100L);

        cartService.addItem(1L, 100L, 2, "Bearer token");
        Cart cart = cartService.addItem(1L, 100L, 3, "Bearer token");

        assertEquals(1, cart.getItems().size());
        assertEquals(5, cart.getItems().getFirst().getQuantity());
    }

    @Test
    void updateQuantitySetsExactValue() {
        seedCartItem(1L, 100L, 2);

        Cart cart = cartService.updateItem(1L, 100L, 7);

        assertEquals(1, cart.getItems().size());
        assertEquals(7, cart.getItems().getFirst().getQuantity());
    }

    @Test
    void invalidQuantityRejected() {
        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> cartService.addItem(1L, 100L, 0, "Bearer token"));

        assertEquals("Quantity should be greater than zero", exception.getMessage());
    }

    @Test
    void removeProductRemovesItCompletely() {
        seedCartItem(1L, 100L, 2);

        Cart cart = cartService.removeItem(1L, 100L);

        assertTrue(cart.getItems().isEmpty());
    }

    @Test
    void clearCartDeletesCartKey() {
        seedCartItem(1L, 100L, 2);

        cartService.clearCart(1L);

        assertTrue(cartService.getCart(1L).getItems().isEmpty());
    }

    @Test
    void checkoutEmptyCartRejected() {
        CheckoutRequestDto requestDto = createCheckoutRequest();

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> cartService.checkout(1L, "user@example.com", requestDto, "Bearer token"));

        assertEquals("Cart is empty", exception.getMessage());
    }

    @Test
    void successfulCheckoutCallsOrderServiceAndClearsCart() {
        seedCartItem(1L, 100L, 2);
        CreateOrderResponseDto orderResponseDto = new CreateOrderResponseDto();
        orderResponseDto.setId(50L);
        orderResponseDto.setStatus("PAYMENT_PENDING");
        orderResponseDto.setTotalAmount(BigDecimal.valueOf(1000));
        orderResponseDto.setPaymentLink("https://pay");

        when(restTemplate.postForObject(
                eq("http://orderService/orders"),
                any(HttpEntity.class),
                eq(CreateOrderResponseDto.class)
        )).thenReturn(orderResponseDto);

        CheckoutResponseDto responseDto = cartService.checkout(
                1L,
                "user@example.com",
                createCheckoutRequest(),
                "Bearer token"
        );

        assertNotNull(responseDto.getOrder());
        assertEquals(50L, responseDto.getOrder().getId());
        assertTrue(responseDto.getCartCleared());
        assertTrue(cartService.getCart(1L).getItems().isEmpty());
    }

    @Test
    void failedOrderResponseRetainsCart() {
        seedCartItem(1L, 100L, 2);
        CreateOrderResponseDto order = new CreateOrderResponseDto();
        order.setStatus("FAILED");
        when(restTemplate.postForObject(eq("http://orderService/orders"), any(HttpEntity.class),
                eq(CreateOrderResponseDto.class))).thenReturn(order);

        CheckoutResponseDto result = cartService.checkout(1L, "user@example.com",
                createCheckoutRequest(), "Bearer token");

        assertFalse(result.getCartCleared());
        assertEquals(2, cartService.getCart(1L).getItems().get(0).getQuantity());
    }

    @Test
    void failedCheckoutRetainsCart() {
        seedCartItem(1L, 100L, 2);

        when(restTemplate.postForObject(
                eq("http://orderService/orders"),
                any(HttpEntity.class),
                eq(CreateOrderResponseDto.class)
        )).thenThrow(new RuntimeException("Order Service unavailable"));

        RuntimeException exception = assertThrows(RuntimeException.class,
                () -> cartService.checkout(1L, "user@example.com", createCheckoutRequest(), "Bearer token"));

        assertEquals("Order Service unavailable", exception.getMessage());
        assertEquals(1, cartService.getCart(1L).getItems().size());
    }

    private void seedCartItem(Long userId, Long productId, Integer quantity) {
        redisData.computeIfAbsent("CART:" + userId, ignored -> new HashMap<>())
                .put("PRODUCT_" + productId, quantity);
    }

    private void mockProductValidation(Long productId) {
        GetProductDto productDto = new GetProductDto();
        productDto.setId(productId);

        GetProductResponseDto responseDto = new GetProductResponseDto();
        responseDto.setProduct(productDto);

        when(restTemplate.exchange(
                eq("http://backendproject/products/{id}"),
                eq(HttpMethod.GET),
                any(HttpEntity.class),
                eq(GetProductResponseDto.class),
                eq(productId)
        )).thenReturn(ResponseEntity.ok(responseDto));
    }

    private CheckoutRequestDto createCheckoutRequest() {
        ShippingAddressDto shippingAddressDto = new ShippingAddressDto();
        shippingAddressDto.setFullName("Piyush");
        shippingAddressDto.setPhoneNumber("9999999999");
        shippingAddressDto.setAddressLine1("Line 1");
        shippingAddressDto.setCity("Pune");
        shippingAddressDto.setState("Maharashtra");
        shippingAddressDto.setPostalCode("411001");
        shippingAddressDto.setCountry("India");

        CheckoutRequestDto requestDto = new CheckoutRequestDto();
        requestDto.setCustomerName("Piyush");
        requestDto.setShippingAddress(shippingAddressDto);
        return requestDto;
    }

    @Test
    void inventoryConflictRetainsAllItems() {
        seedCartItem(1L, 100L, 100);
        when(restTemplate.postForObject(eq("http://orderService/orders"), any(HttpEntity.class),
                eq(CreateOrderResponseDto.class))).thenThrow(new HttpClientErrorException(HttpStatus.CONFLICT));
        var error = assertThrows(HttpClientErrorException.class, () ->
                cartService.checkout(1L, "user@example.com", createCheckoutRequest(), "Bearer test"));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals(100, cartService.getCart(1L).getItems().getFirst().getQuantity());
    }
}
