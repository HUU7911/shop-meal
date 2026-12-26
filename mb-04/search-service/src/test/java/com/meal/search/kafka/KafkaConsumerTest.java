package com.meal.search.kafka;

import com.meal.contract.event.CategoryEvent;
import com.meal.contract.event.ProductEvent;
import com.meal.search.document.ProductDocument;
import com.meal.search.repository.ProductSearchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class KafkaConsumerTest {

    private ProductSearchRepository repository;
    private KafkaConsumer consumer;

    @BeforeEach
    void setUp() {
        repository = mock(ProductSearchRepository.class);
        consumer = new KafkaConsumer(repository);
    }

    @Test
    void consume_createdEvent_mapsAndSavesProduct() {
        ProductEvent event = ProductEvent.builder()
                .eventType("CREATED")
                .id("p-1")
                .name("Ca phe sua")
                .position("A1")
                .timeWork("08:00-22:00")
                .description("Mo ta")
                .size(List.of("M", "L"))
                .price(List.of(new BigDecimal("25000")))
                .images(List.of("image.jpg"))
                .categories(Set.of(CategoryEvent.builder().name("CAFE").description("Coffee").build()))
                .build();

        consumer.consume(event);

        ArgumentCaptor<ProductDocument> captor = ArgumentCaptor.forClass(ProductDocument.class);
        verify(repository).save(captor.capture());
        ProductDocument saved = captor.getValue();
        assertEquals("p-1", saved.getId());
        assertEquals("Ca phe sua", saved.getName());
        assertEquals("A1", saved.getPosition());
        assertEquals(1, saved.getCategories().size());
        assertEquals("CAFE", saved.getCategories());
    }

    @Test
    void consume_updatedEvent_savesProduct() {
        ProductEvent event = ProductEvent.builder().eventType("UPDATED").id("p-2").name("Updated").build();

        consumer.consume(event);

        verify(repository).save(argThat(product -> "p-2".equals(product.getId())));
    }

    @Test
    void consume_deletedEvent_deletesById() {
        consumer.consume(ProductEvent.builder().eventType("DELETED").id("p-3").build());

        verify(repository).deleteById("p-3");
        verify(repository, never()).save(any(ProductDocument.class));
    }

    @Test
    void consume_nullOrInvalidEvent_ignoresEvent() {
        consumer.consume(null);
        consumer.consume(ProductEvent.builder().eventType("CREATED").id(" ").build());

        verifyNoInteractions(repository);
    }

    @Test
    void consume_unsupportedEventType_doesNotChangeIndex() {
        consumer.consume(ProductEvent.builder().eventType("UNKNOWN").id("p-4").build());

        verifyNoInteractions(repository);
    }

    @Test
    void consume_nullCategories_mapsToEmptyList() {
        consumer.consume(ProductEvent.builder().eventType("CREATED").id("p-5").build());

        verify(repository).save(argThat(product -> product.getCategories() != null
                && product.getCategories().isEmpty()));
    }
}
