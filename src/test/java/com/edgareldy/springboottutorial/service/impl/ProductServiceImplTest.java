package com.edgareldy.springboottutorial.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.edgareldy.springboottutorial.dto.common.PageResponse;
import com.edgareldy.springboottutorial.dto.product.ProductRequest;
import com.edgareldy.springboottutorial.dto.product.ProductResponse;
import com.edgareldy.springboottutorial.entity.Category;
import com.edgareldy.springboottutorial.entity.Product;
import com.edgareldy.springboottutorial.exception.BusinessRuleException;
import com.edgareldy.springboottutorial.exception.ResourceNotFoundException;
import com.edgareldy.springboottutorial.mapper.ProductImageMapper;
import com.edgareldy.springboottutorial.mapper.ProductMapper;
import com.edgareldy.springboottutorial.repository.CategoryRepository;
import com.edgareldy.springboottutorial.repository.OrderRepository;
import com.edgareldy.springboottutorial.repository.ProductImageRepository;
import com.edgareldy.springboottutorial.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

/**
 * Unit tests for {@link ProductServiceImpl}, with {@link ProductRepository},
 * {@link CategoryRepository}, and {@link ProductMapper} mocked.
 * <p>
 * Created edgar.muhamyangabo on 7/4/26
 * Author : edgar.muhamyangabo
 * Date : 7/4/26
 * Project : spring-boot-tutorial
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceImplTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductMapper productMapper;

    @Mock
    private ProductImageRepository productImageRepository;

    @Mock
    private ProductImageMapper productImageMapper;

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private ProductServiceImpl productService;

    private Category category;
    private Product product;
    private ProductResponse productResponse;

    @BeforeEach
    void setUp() {
        category = Category.builder().id(1L).categoryName("Electronics").build();
        product = Product.builder().id(1L).category(category).productName("Keyboard")
                .unitPrice(new BigDecimal("79.99")).active(true).build();
        productResponse = new ProductResponse(1L, "Keyboard", new BigDecimal("79.99"), null, true, 0, 1L, "Electronics", List.of());
    }

    @Test
    void _01_ShouldUsePlainFindAll_WhenNoCategoryIdGiven() {
        Pageable pageable = PageRequest.of(0, 10);
        when(productRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(product), pageable, 1));
        when(productMapper.toResponse(product)).thenReturn(productResponse);

        PageResponse<ProductResponse> result = productService.findAll(null, null, null, null, pageable);

        assertThat(result.content()).containsExactly(productResponse);
    }

    @Test
    void _02_ShouldFilterByCategory_WhenCategoryIdGiven() {
        Pageable pageable = PageRequest.of(0, 10);
        when(productRepository.findByCategoryId(1L, pageable))
                .thenReturn(new PageImpl<>(List.of(product), pageable, 1));
        when(productMapper.toResponse(product)).thenReturn(productResponse);

        PageResponse<ProductResponse> result = productService.findAll(1L, null, null, null, pageable);

        assertThat(result.content()).containsExactly(productResponse);
        verify(productRepository, never()).findAll(pageable);
    }

    @Test
    void _03_ShouldUseSpecification_WhenAdvancedFilterGiven() {
        Pageable pageable = PageRequest.of(0, 10);
        when(productRepository.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(product), pageable, 1));
        when(productMapper.toResponse(product)).thenReturn(productResponse);

        PageResponse<ProductResponse> result =
                productService.findAll(null, "key", new BigDecimal("50"), new BigDecimal("100"), pageable);

        assertThat(result.content()).containsExactly(productResponse);
        verify(productRepository, never()).findAll(pageable);
        verify(productRepository, never()).findByCategoryId(any(), any());
    }

    @Test
    void _04_ShouldReturnResponse_WhenProductFound() {
        when(productRepository.findByIdWithCategory(1L)).thenReturn(Optional.of(product));
        when(productMapper.toDetailResponse(eq(product), anyList())).thenReturn(productResponse);

        assertThat(productService.findById(1L)).isEqualTo(productResponse);
    }

    @Test
    void _05_ShouldThrowNotFound_WhenProductMissing() {
        when(productRepository.findByIdWithCategory(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void _06_ShouldResolveCategoryAndSave_WhenCreatingProduct() {
        ProductRequest request = new ProductRequest(1L, "Keyboard", null, new BigDecimal("79.99"), 0);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(productMapper.toEntity(request, category)).thenReturn(product);
        when(productRepository.save(product)).thenReturn(product);
        when(productMapper.toResponse(product)).thenReturn(productResponse);

        assertThat(productService.create(request)).isEqualTo(productResponse);
    }

    @Test
    void _07_ShouldThrowNotFound_WhenCategoryMissingOnCreate() {
        ProductRequest request = new ProductRequest(99L, "Keyboard", null, new BigDecimal("79.99"), 0);
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.create(request))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(productRepository, never()).save(any());
    }

    @Test
    void _08_ShouldResolveCategoryAndSave_WhenUpdatingProduct() {
        ProductRequest request = new ProductRequest(1L, "Mechanical Keyboard", null, new BigDecimal("99.99"), 0);
        ProductResponse updatedResponse =
                new ProductResponse(1L, "Mechanical Keyboard", new BigDecimal("99.99"), null, true, 0, 1L, "Electronics", List.of());
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(productRepository.save(product)).thenReturn(product);
        when(productMapper.toResponse(product)).thenReturn(updatedResponse);

        assertThat(productService.update(1L, request)).isEqualTo(updatedResponse);

        verify(productMapper).updateEntityFromRequest(request, category, product);
    }

    @Test
    void _09_ShouldThrowNotFound_WhenProductMissingOnUpdate() {
        ProductRequest request = new ProductRequest(1L, "Mechanical Keyboard", null, new BigDecimal("99.99"), 0);
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.update(99L, request))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(productRepository, never()).save(any());
    }

    @Test
    void _10_ShouldThrowNotFound_WhenCategoryMissingOnUpdate() {
        ProductRequest request = new ProductRequest(99L, "Mechanical Keyboard", null, new BigDecimal("99.99"), 0);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.update(1L, request))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(productRepository, never()).save(any());
    }

    @Test
    void _11_ShouldRemoveProduct_WhenProductExists() {
        when(productRepository.existsById(1L)).thenReturn(true);
        when(orderRepository.existsByProductId(1L)).thenReturn(false);

        productService.delete(1L);

        verify(productRepository).deleteById(1L);
    }

    @Test
    void _12_ShouldThrowNotFound_WhenProductMissingOnDelete() {
        when(productRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> productService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(productRepository, never()).deleteById(any());
    }

    @Test
    void _13_ShouldThrowBusinessRule_WhenProductHasExistingOrders() {
        when(productRepository.existsById(1L)).thenReturn(true);
        when(orderRepository.existsByProductId(1L)).thenReturn(true);

        assertThatThrownBy(() -> productService.delete(1L))
                .isInstanceOf(BusinessRuleException.class);

        verify(productRepository, never()).deleteById(any());
    }
}
