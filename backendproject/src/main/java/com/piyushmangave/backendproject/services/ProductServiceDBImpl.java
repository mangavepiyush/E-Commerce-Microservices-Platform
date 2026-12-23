package com.piyushmangave.backendproject.services;

import java.math.BigDecimal;

import com.piyushmangave.backendproject.exceptions.ProductNotFoundException;
import com.piyushmangave.backendproject.models.Category;
import com.piyushmangave.backendproject.models.Product;
import com.piyushmangave.backendproject.repositories.CategoryRepository;
import com.piyushmangave.backendproject.repositories.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;

@Service("dbProductService")
public class ProductServiceDBImpl implements ProductService
{
    private ProductRepository productRepository;
    private CategoryRepository categoryRepository;
    private RedisTemplate<String, Object> redisTemplate;
    @Autowired
    private ObjectMapper objectMapper;

    public ProductServiceDBImpl(ProductRepository productRepository, CategoryRepository categoryRepository, RedisTemplate<String, Object> redisTemplate)
    {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public Product createProduct(Product product)
    {
        product.setPrice(validPrice(product.getPrice()));
        String categoryName = product.getCategory().getName();
        Optional<Category> category = categoryRepository.findByName(categoryName);
        Category toBePutInProduct = null;
        if(category.isEmpty())
        {
            Category toSaveCategory = new Category();
            toSaveCategory.setName(categoryName);
            toBePutInProduct = categoryRepository.save(toSaveCategory);
        }
        else
        {
            toBePutInProduct = category.get();
        }

        product.setCategory(toBePutInProduct);
        Product savedProduct = productRepository.save(product);
        return savedProduct;
    }

    @Override
    public List<Product> getAllProducts()
    {
        return productRepository.findAll();
    }

    @Override
    public Product getSingleProduct(Long productId) throws ProductNotFoundException
    {
        Product product = (Product) redisTemplate.opsForHash().get("PRODUCTS:v2", "PRODUCT_" + productId);

        if (product != null) {
            System.out.println(product.getTitle() + " is fetched from Redis cache");
            return product;
        }

        Optional<Product> productOptional = productRepository.findById(productId);
        if(productOptional.isEmpty())
        {
            throw new ProductNotFoundException();
        }

        redisTemplate.opsForHash().put("PRODUCTS:v2","PRODUCT_"+productId,productOptional.get());

        return productOptional.get();
    }

    @Override
    public Product partialUpdateProduct(Long productId, Product product) throws ProductNotFoundException {
        Optional<Product> productToUpdateOptional = productRepository.findById(productId);

        if(productToUpdateOptional.isEmpty())
        {
            throw new ProductNotFoundException();
        }

        Product productToUpdate = productToUpdateOptional.get();

        if(product.getDescription() != null)
        {
            productToUpdate.setDescription(product.getDescription());
        }

        if(product.getPrice() != null)
        {
            productToUpdate.setPrice(validPrice(product.getPrice()));
        }

        if(product.getTitle() != null)
        {
            productToUpdate.setTitle(product.getTitle());
        }

        if(product.getCategory() != null)
        {
            String categoryName = product.getCategory().getName();
            Optional<Category> category = categoryRepository.findByName(categoryName);
            Category toBePutInProduct = null;
            if(category.isEmpty())
            {
                Category toSaveCategory = new Category();
                toSaveCategory.setName(categoryName);
                toBePutInProduct = categoryRepository.save(toSaveCategory);
            }
            else
            {
                toBePutInProduct = category.get();
            }

            productToUpdate.setCategory(toBePutInProduct);
        }

        Product updated = productRepository.save(productToUpdate);
        redisTemplate.opsForHash().delete("PRODUCTS:v2", "PRODUCT_" + productId);
        return updated;
    }

    private BigDecimal validPrice(BigDecimal value) {
        if (value == null || value.signum() <= 0 || value.stripTrailingZeros().scale() > 2
                || value.precision() - value.scale() > 17) {
            throw new IllegalArgumentException("Price must be positive with at most two decimal places");
        }
        return value.setScale(2);
    }
}
