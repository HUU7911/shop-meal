package com.meal.search.controller;

import com.meal.contract.common.PageResponse;
import com.meal.contract.constant.SortOption;
import com.meal.search.document.ProductDocument;
import com.meal.search.service.ProductSearchService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

class SearchControllerTest {

    @Test
    void searchProduct_delegatesAllParametersToService() {
        ProductSearchService service = mock(ProductSearchService.class);
        SearchController controller = new SearchController(service);
        PageResponse<ProductDocument> page = PageResponse.<ProductDocument>builder().build();
        when(service.searchProduct("coffee", "CAFE", null, BigDecimal.TEN,
                BigDecimal.valueOf(100), SortOption.PRICE_ASC, 1, 10)).thenReturn(page);

        var response = controller.searchProduct("coffee", "CAFE", null,
                BigDecimal.TEN, BigDecimal.valueOf(100), SortOption.PRICE_ASC, 1, 10);

        assertNotNull(response);
        verify(service).searchProduct("coffee", "CAFE", null, BigDecimal.TEN,
                BigDecimal.valueOf(100), SortOption.PRICE_ASC, 1, 10);
    }
}
