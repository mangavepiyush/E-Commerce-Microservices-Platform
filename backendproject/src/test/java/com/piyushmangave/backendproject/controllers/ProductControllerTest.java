package com.piyushmangave.backendproject.controllers;

import java.math.BigDecimal;

import com.piyushmangave.backendproject.dtos.products.*;
import com.piyushmangave.backendproject.exceptions.ProductNotFoundException;
import com.piyushmangave.backendproject.models.Product;
import com.piyushmangave.backendproject.services.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProductControllerTest {

    @org.mockito.InjectMocks
    private ProductController productController;

    @org.mockito.Mock
    private ProductService productService;

    @org.mockito.Mock
    private RestTemplate restTemplate;

    @Captor
    private ArgumentCaptor<Long> idCaptor;

    @Captor
    private ArgumentCaptor<Product> productCaptor;

    private Product testProduct;
    private CreateProductRequestDto createProductRequestDto;

    @BeforeEach
    public void setUp() {
        testProduct = new Product();
        testProduct.setId(1L);
        testProduct.setPrice(BigDecimal.valueOf(1000));
        testProduct.setTitle("Iphone 16");
        testProduct.setDescription("Fastest Iphone");

        createProductRequestDto = new CreateProductRequestDto();
        createProductRequestDto.setTitle("Iphone 16");
        createProductRequestDto.setPrice(BigDecimal.valueOf(1000));
        createProductRequestDto.setDescription("Fastest Iphone");
    }

    // GET /products/{id} Tests
    @Test
    public void testGetSingleProduct_WhenValidIdIsPassed_ReturnsProductSuccessfully() throws ProductNotFoundException {
        //Arrange
        when(productService.getSingleProduct(1L)).thenReturn(testProduct);

        //Act
        GetProductResponseDto responseEntity = productController.getSingleProduct(1L);

        //Assert
        assertNotNull(responseEntity);
        assertNotNull(responseEntity.getProduct());
        assertEquals(BigDecimal.valueOf(1000), responseEntity.getProduct().getPrice());
        assertEquals("Iphone 16", responseEntity.getProduct().getTitle());

        verify(productService).getSingleProduct(idCaptor.capture());
        assertEquals(1L, idCaptor.getValue());
    }

    @Test
    public void testGetSingleProduct_WhenInvalidIdIsPassed_ThrowsProductNotFoundException() throws ProductNotFoundException {
        //Arrange
        when(productService.getSingleProduct(999L)).thenThrow(new ProductNotFoundException());

        //Act & Assert
        assertThrows(ProductNotFoundException.class, () -> productController.getSingleProduct(999L));

        verify(productService).getSingleProduct(idCaptor.capture());
        assertEquals(999L, idCaptor.getValue());
    }

    // GET /products Tests
    @Test
    public void testGetAllProducts_ReturnsAllProductsSuccessfully() {
        //Arrange
        Product product1 = new Product();
        product1.setId(1L);
        product1.setTitle("Product 1");
        product1.setPrice(BigDecimal.valueOf(100));

        Product product2 = new Product();
        product2.setId(2L);
        product2.setTitle("Product 2");
        product2.setPrice(BigDecimal.valueOf(200));

        List<Product> products = new ArrayList<>();
        products.add(product1);
        products.add(product2);

        when(productService.getAllProducts()).thenReturn(products);

        //Act
        GetAllProductsResponseDto response = productController.getAllProducts();

        //Assert
        assertNotNull(response);
        assertNotNull(response.getProducts());
        assertEquals(2, response.getProducts().size());
        assertEquals("Product 1", response.getProducts().get(0).getTitle());
        assertEquals("Product 2", response.getProducts().get(1).getTitle());

        verify(productService).getAllProducts();
    }

    @Test
    public void testGetAllProducts_WhenNoProducts_ReturnsEmptyList() {
        //Arrange
        List<Product> emptyList = new ArrayList<>();
        when(productService.getAllProducts()).thenReturn(emptyList);

        //Act
        GetAllProductsResponseDto response = productController.getAllProducts();

        //Assert
        assertNotNull(response);
        assertNotNull(response.getProducts());
        assertEquals(0, response.getProducts().size());

        verify(productService).getAllProducts();
    }

    // POST /products Tests
    @Test
    public void testCreateProduct_WhenValidTokenAndProductData_CreatesProductSuccessfully() {
        //Arrange
        String token = "valid-token";
        when(productService.createProduct(any(Product.class))).thenReturn(testProduct);

        //Act
        CreateProductResponseDto response = productController.createProduct(token, createProductRequestDto);

        //Assert
        assertNotNull(response);
        assertEquals(BigDecimal.valueOf(1000), response.getPrice());
        assertEquals("Iphone 16", response.getTitle());
        assertEquals(1L, response.getId());

        verify(productService).createProduct(productCaptor.capture());
        assertEquals("Iphone 16", productCaptor.getValue().getTitle());
    }

    // PATCH /products/{id} Tests
    @Test
    public void testUpdateProduct_WhenValidIdAndData_UpdatesProductSuccessfully() throws ProductNotFoundException {
        //Arrange
        Product updatedProduct = new Product();
        updatedProduct.setId(1L);
        updatedProduct.setTitle("Iphone 17");
        updatedProduct.setPrice(BigDecimal.valueOf(1200));
        updatedProduct.setDescription("Newer Iphone");

        CreateProductDto updateDto = new CreateProductDto();
        updateDto.setTitle("Iphone 17");
        updateDto.setPrice(BigDecimal.valueOf(1200));

        when(productService.partialUpdateProduct(eq(1L), any(Product.class)))
                .thenReturn(updatedProduct);

        //Act
        PatchProductResponseDto response = productController.updateProduct(1L, updateDto);

        //Assert
        assertNotNull(response);
        assertNotNull(response.getProduct());
        assertEquals("Iphone 17", response.getProduct().getTitle());
        assertEquals(BigDecimal.valueOf(1200), response.getProduct().getPrice());

        verify(productService).partialUpdateProduct(eq(1L), any(Product.class));
    }

    @Test
    public void testUpdateProduct_WhenInvalidId_ThrowsProductNotFoundException() throws ProductNotFoundException {
        //Arrange
        CreateProductDto updateDto = new CreateProductDto();
        updateDto.setTitle("Iphone 17");

        when(productService.partialUpdateProduct(eq(999L), any(Product.class)))
                .thenThrow(new ProductNotFoundException());

        //Act & Assert
        assertThrows(ProductNotFoundException.class,
                () -> productController.updateProduct(999L, updateDto));

        verify(productService).partialUpdateProduct(eq(999L), any(Product.class));
    }

    @Test
    public void testUpdateProduct_WhenPartialUpdate_UpdatesOnlyProvidedFields() throws ProductNotFoundException {
        //Arrange
        Product updatedProduct = new Product();
        updatedProduct.setId(1L);
        updatedProduct.setTitle("Updated Title");
        updatedProduct.setPrice(BigDecimal.valueOf(1000));

        CreateProductDto partialUpdateDto = new CreateProductDto();
        partialUpdateDto.setTitle("Updated Title");

        when(productService.partialUpdateProduct(eq(1L), any(Product.class)))
                .thenReturn(updatedProduct);

        //Act
        PatchProductResponseDto response = productController.updateProduct(1L, partialUpdateDto);

        //Assert
        assertNotNull(response);
        assertEquals("Updated Title", response.getProduct().getTitle());

        verify(productService).partialUpdateProduct(eq(1L), any(Product.class));
    }
}
