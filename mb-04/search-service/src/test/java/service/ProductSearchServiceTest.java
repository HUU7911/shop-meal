package com.meal.search.service;

import com.meal.contract.common.PageResponse;
import com.meal.contract.constant.SortOption;
import com.meal.search.document.ProductDocument;
import com.meal.search.exception.AppException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;

import java.math.BigDecimal;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ProductSearchServiceTest {

    private ElasticsearchOperations operations;
    private ProductQueryBuilder queryBuilder;
    private ProductSearchService service;

    @BeforeEach
    void setUp() {
        operations = mock(ElasticsearchOperations.class);
        queryBuilder = mock(ProductQueryBuilder.class);
        service = new ProductSearchService(operations, queryBuilder);
        when(queryBuilder.build(any(), any(), any(), any(), any()))
                .thenReturn(co.elastic.clients.elasticsearch._types.query_dsl.Query.of(q -> q.matchAll(m -> m)));
    }

    @Test
    void searchProduct_returnsPageResponseWhenElasticsearchFindsProducts() {
        ProductDocument product = ProductDocument.builder().id("p-1").name("Com ga").build();
        SearchHit<ProductDocument> hit = mock(SearchHit.class);
        when(hit.getContent()).thenReturn(product);
        SearchHits<ProductDocument> hits = mock(SearchHits.class);
        when(hits.stream()).thenReturn(Stream.of(hit));
        when(hits.getTotalHits()).thenReturn(1L);
        when(operations.search(any(NativeQuery.class), eq(ProductDocument.class))).thenReturn(hits);

        PageResponse<ProductDocument> result = service.searchProduct(
                "com ga", null, null, null, null, SortOption.RELEVANCE, 0, 20);

        assertNotNull(result);
        verify(queryBuilder).build("com ga", null, null, null, null);
        verify(operations).search(any(NativeQuery.class), eq(ProductDocument.class));
    }

    @Test
    void searchProduct_throwsIllegalArgumentWhenMinimumPriceExceedsMaximum() {
        assertThrows(IllegalArgumentException.class, () -> service.searchProduct(
                null, null, null, new BigDecimal("100"), new BigDecimal("50"),
                SortOption.RELEVANCE, 0, 20));

        verifyNoInteractions(operations);
    }

    @Test
    void searchProduct_wrapsElasticsearchDataAccessFailure() {
        when(operations.search(any(NativeQuery.class), eq(ProductDocument.class)))
                .thenThrow(new DataAccessResourceFailureException("Elasticsearch is down"));

        assertThrows(AppException.class, () -> service.searchProduct(
                "coffee", null, null, null, null, SortOption.RELEVANCE, 0, 20));
    }
}
