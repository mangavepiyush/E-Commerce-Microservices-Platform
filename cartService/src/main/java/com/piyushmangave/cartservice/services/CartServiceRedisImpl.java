package com.piyushmangave.cartservice.services;

import com.piyushmangave.cartservice.dtos.cart.CheckoutRequestDto;
import com.piyushmangave.cartservice.dtos.cart.CheckoutResponseDto;
import com.piyushmangave.cartservice.dtos.orders.CreateOrderItemDto;
import com.piyushmangave.cartservice.dtos.orders.CreateOrderRequestDto;
import com.piyushmangave.cartservice.dtos.orders.CreateOrderResponseDto;
import com.piyushmangave.cartservice.dtos.products.GetProductResponseDto;
import com.piyushmangave.cartservice.models.Cart;
import com.piyushmangave.cartservice.models.CartItem;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service("redisCartService")
public class CartServiceRedisImpl implements CartService {
    private static final String CART_KEY_PREFIX = "CART:";
    private static final String PRODUCT_FIELD_PREFIX = "PRODUCT_";

    private final RedisTemplate<String, Object> redisTemplate;
    private final RestTemplate restTemplate;

    public CartServiceRedisImpl(RedisTemplate<String, Object> redisTemplate, RestTemplate restTemplate) {
        this.redisTemplate = redisTemplate;
        this.restTemplate = restTemplate;
    }

    @Override
    public Cart getCart(Long userId) {
        validateUserId(userId);

        Cart cart = new Cart(userId);
        Map<Object, Object> cartEntries = redisTemplate.opsForHash().entries(getCartKey(userId));

        for (Map.Entry<Object, Object> entry : cartEntries.entrySet()) {
            CartItem item = new CartItem();
            item.setProductId(extractProductId(entry.getKey()));
            item.setQuantity(extractQuantity(entry.getValue()));
            cart.getItems().add(item);
        }

        cart.getItems().sort(Comparator.comparing(CartItem::getProductId));
        return cart;
    }

    @Override
    public Cart addItem(Long userId, Long productId, Integer quantity, String authorizationHeader) {
        validateUserId(userId);
        validateProductId(productId);
        validateQuantity(quantity);
        validateProductExists(productId, authorizationHeader);

        String cartKey = getCartKey(userId);
        String productField = getProductField(productId);

        Integer existingQuantity = extractQuantity(redisTemplate.opsForHash().get(cartKey, productField));
        redisTemplate.opsForHash().put(cartKey, productField, existingQuantity + quantity);

        return getCart(userId);
    }

    @Override
    public Cart updateItem(Long userId, Long productId, Integer quantity) {
        validateUserId(userId);
        validateProductId(productId);
        validateQuantity(quantity);

        String cartKey = getCartKey(userId);
        String productField = getProductField(productId);

        if (redisTemplate.opsForHash().get(cartKey, productField) == null) {
            throw new RuntimeException("Product is not present in cart");
        }

        redisTemplate.opsForHash().put(cartKey, productField, quantity);
        return getCart(userId);
    }

    @Override
    public Cart removeItem(Long userId, Long productId) {
        validateUserId(userId);
        validateProductId(productId);

        redisTemplate.opsForHash().delete(getCartKey(userId), getProductField(productId));
        return getCart(userId);
    }

    @Override
    public void clearCart(Long userId) {
        validateUserId(userId);
        redisTemplate.delete(getCartKey(userId));
    }

    @Override
    public CheckoutResponseDto checkout(
            Long userId,
            String userEmail,
            CheckoutRequestDto requestDto,
            String authorizationHeader) {
        validateUserId(userId);

        if (userEmail == null || userEmail.isBlank()) {
            throw new RuntimeException("User email is mandatory");
        }

        if (requestDto == null) {
            throw new RuntimeException("Checkout request is mandatory");
        }

        if (requestDto.getCustomerName() == null || requestDto.getCustomerName().isBlank()) {
            throw new RuntimeException("Customer name is mandatory");
        }

        if (requestDto.getShippingAddress() == null) {
            throw new RuntimeException("Shipping address is mandatory");
        }

        Cart cart = getCart(userId);
        if (cart.getItems().isEmpty()) {
            throw new RuntimeException("Cart is empty");
        }

        CreateOrderRequestDto createOrderRequestDto = new CreateOrderRequestDto();
        createOrderRequestDto.setUserId(userId);
        createOrderRequestDto.setUserEmail(userEmail);
        createOrderRequestDto.setCustomerName(requestDto.getCustomerName());
        createOrderRequestDto.setShippingAddress(requestDto.getShippingAddress());

        List<CreateOrderItemDto> orderItems = new ArrayList<>();
        for (CartItem cartItem : cart.getItems()) {
            CreateOrderItemDto orderItemDto = new CreateOrderItemDto();
            orderItemDto.setProductId(cartItem.getProductId());
            orderItemDto.setQuantity(cartItem.getQuantity());
            orderItems.add(orderItemDto);
        }
        createOrderRequestDto.setOrderItems(orderItems);

        CreateOrderResponseDto orderResponseDto = restTemplate.postForObject(
                "http://orderService/orders",
                createHttpEntity(createOrderRequestDto, authorizationHeader),
                CreateOrderResponseDto.class
        );

        if (orderResponseDto == null) {
            throw new RuntimeException("Order Service returned an empty response");
        }

        CheckoutResponseDto checkoutResponseDto = new CheckoutResponseDto();
        checkoutResponseDto.setOrder(orderResponseDto);
        if (!"PAYMENT_PENDING".equals(orderResponseDto.getStatus())
                || orderResponseDto.getPaymentLink() == null || orderResponseDto.getPaymentLink().isBlank()) {
            checkoutResponseDto.setCartCleared(false);
            checkoutResponseDto.setMessage("Payment link unavailable. Your cart has been retained.");
            return checkoutResponseDto;
        }

        try {
            Boolean deleted = redisTemplate.delete(getCartKey(userId));
            checkoutResponseDto.setCartCleared(Boolean.TRUE.equals(deleted));
            if (Boolean.TRUE.equals(deleted)) {
                checkoutResponseDto.setMessage("Checkout successful");
            } else {
                checkoutResponseDto.setMessage("Order created successfully, but cart could not be cleared");
            }
        } catch (Exception exception) {
            checkoutResponseDto.setCartCleared(false);
            checkoutResponseDto.setMessage("Order created successfully, but cart clearing failed");
        }

        return checkoutResponseDto;
    }

    private void validateProductExists(Long productId, String authorizationHeader) {
        ResponseEntity<GetProductResponseDto> responseEntity = restTemplate.exchange(
                "http://backendproject/products/{id}",
                HttpMethod.GET,
                createHttpEntity(authorizationHeader),
                GetProductResponseDto.class,
                productId
        );

        GetProductResponseDto responseDto = responseEntity.getBody();
        if (responseDto == null || responseDto.getProduct() == null) {
            throw new RuntimeException("Product not found with id: " + productId);
        }
    }

    private HttpEntity<String> createHttpEntity(String authorizationHeader) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authorizationHeader);
        return new HttpEntity<>(headers);
    }

    private HttpEntity<Object> createHttpEntity(Object body, String authorizationHeader) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", authorizationHeader);
        return new HttpEntity<>(body, headers);
    }

    private String getCartKey(Long userId) {
        return CART_KEY_PREFIX + userId;
    }

    private String getProductField(Long productId) {
        return PRODUCT_FIELD_PREFIX + productId;
    }

    private void validateUserId(Long userId) {
        if (userId == null) {
            throw new RuntimeException("User id is mandatory");
        }
    }

    private void validateProductId(Long productId) {
        if (productId == null) {
            throw new RuntimeException("Product id is mandatory");
        }
    }

    private void validateQuantity(Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new RuntimeException("Quantity should be greater than zero");
        }
    }

    private Long extractProductId(Object productField) {
        if (productField == null) {
            throw new RuntimeException("Cart entry key is invalid");
        }

        String value = String.valueOf(productField);
        if (!value.startsWith(PRODUCT_FIELD_PREFIX)) {
            throw new RuntimeException("Cart entry key is invalid");
        }

        return Long.valueOf(value.substring(PRODUCT_FIELD_PREFIX.length()));
    }

    private Integer extractQuantity(Object value) {
        if (value == null) {
            return 0;
        }

        if (value instanceof Number number) {
            return number.intValue();
        }

        return Integer.valueOf(String.valueOf(value));
    }
}
