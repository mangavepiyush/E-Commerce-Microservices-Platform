package com.piyushmangave.backendproject.controllers;

import java.math.BigDecimal;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.piyushmangave.backendproject.dtos.products.CreateProductRequestDto;
import com.piyushmangave.backendproject.models.Product;
import com.piyushmangave.backendproject.services.ProductServiceDBImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import org.springframework.http.MediaType;




@WebMvcTest(ProductController.class)
@org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
@org.springframework.context.annotation.Import(com.piyushmangave.backendproject.configs.SecurityConfig.class)
public class ProductControllerMvcTest {

    @MockitoBean
    private org.springframework.security.oauth2.jwt.JwtDecoder decoder;

    @BeforeEach
    void configureTokens() {
        var jwt = org.springframework.security.oauth2.jwt.Jwt.withTokenValue("admin")
                .header("alg", "HS256").claim("roles", List.of("ROLE_ADMIN")).build();
        when(decoder.decode("admin")).thenReturn(jwt);
    }

    @Test
    void missingTokenIsRejected() throws Exception {
        mockMvc.perform(post("/products").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().is4xxClientError());
        org.mockito.Mockito.verifyNoInteractions(productService);
    }

    @Test
    void invalidTokenIsRejected() throws Exception {
        when(decoder.decode("invalid")).thenThrow(new org.springframework.security.oauth2.jwt.BadJwtException("Invalid"));
        mockMvc.perform(post("/products").header("Authorization", "Bearer invalid")
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isUnauthorized());
        org.mockito.Mockito.verifyNoInteractions(productService);
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean(name = "dbProductService")
    private ProductServiceDBImpl productService;

    @MockitoBean
    private RestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    public void TestGetAllProducts_RunsSuccessfully() throws Exception {

        Product product = new Product();
        product.setId(1L);
        product.setTitle("Iphone 16");
        List<Product> productList = new ArrayList<>();
        productList.add(product);
        when(productService.getAllProducts()).thenReturn(productList);


        mockMvc.perform(get("/products").header("Authorization", "Bearer admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products").isArray())
                .andExpect(jsonPath("$.products[0].id").value(1))
                .andExpect(jsonPath("$.products[0].title").value("Iphone 16"));
    }

    @Test
    public void TestCreateProduct_RunsSuccessfully() throws Exception {

        // Arrange
        CreateProductRequestDto requestDto = new CreateProductRequestDto();
        requestDto.setTitle("Iphone 16");
        requestDto.setPrice(BigDecimal.valueOf(100000));

        Product product = new Product();
        product.setId(1L);
        product.setTitle("Iphone 16");
        product.setPrice(BigDecimal.valueOf(100000));

        when(productService.createProduct(any(Product.class)))
                .thenReturn(product);

        // Act & Assert
        mockMvc.perform(post("/products")
                        .header("Authorization", "Bearer admin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Iphone 16"));
    }

}
