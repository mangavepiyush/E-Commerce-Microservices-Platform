package com.piyushmangave.backendproject.repositories;

import com.piyushmangave.backendproject.models.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long>
{
    @Override
    Product save(Product product);

    @Override
    void delete(Product product);

    @Override
    List<Product> findAll();

    Optional<Product> findById(Long id);

    List<Product>
    findAllByCategory_Subcategories_SurnameEquals(String subcategorySurname);

    @Query("select p " +
            "from Product p " +
            "where p.category.subcategories.surname = :categorySurname")
        // select * from products p where p.id = ?
    List<Product> blablabla(@Param("categorySurname") String categorySurname);

    @Query("select p from Product p where p.id > :idGreaterThan")
    List<Product> somethingsomething(@Param("idGreaterThan") Long idGreaterThan);

    @Query(
            value = CustomQueries.GET_PRODUCTS_WITH_SUBCATEGORY_NAME,
            nativeQuery = true
    )
    List<Product> somesome2();

    List<Product> findByTitleContaining(String query);

    Page<Product> findAllByTitleContainingAndCategory_Id(
            String title, Long categoryId, Pageable pageable
    );
}
