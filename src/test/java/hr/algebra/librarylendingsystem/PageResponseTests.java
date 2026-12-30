package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.web.api.dto.PageResponse;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PageResponseTests {

    @Test
    void mapsPageContentToResponseDtos() {
        Page<SourceItem> source = new PageImpl<>(
                List.of(
                        new SourceItem(1L, "Clean Code"),
                        new SourceItem(2L, "The Hobbit")
                ),
                PageRequest.of(0, 2),
                5
        );

        PageResponse<ResponseItem> response = PageResponse.from(
                source,
                item -> new ResponseItem(
                        item.id(),
                        item.name()
                )
        );

        assertEquals(
                List.of(
                        new ResponseItem(1L, "Clean Code"),
                        new ResponseItem(2L, "The Hobbit")
                ),
                response.content()
        );

        assertEquals(0, response.page());
        assertEquals(2, response.size());
        assertEquals(5L, response.totalElements());
        assertEquals(3, response.totalPages());
        assertTrue(response.first());
        assertFalse(response.last());
    }

    @Test
    void preservesMiddlePageMetadata() {
        Page<String> source = new PageImpl<>(
                List.of("Third", "Fourth"),
                PageRequest.of(1, 2),
                6
        );

        PageResponse<String> response = PageResponse.from(
                source,
                Function.identity()
        );

        assertEquals(1, response.page());
        assertEquals(2, response.size());
        assertEquals(6L, response.totalElements());
        assertEquals(3, response.totalPages());
        assertFalse(response.first());
        assertFalse(response.last());
    }

    @Test
    void preservesLastPartialPageMetadata() {
        Page<String> source = new PageImpl<>(
                List.of("Fifth"),
                PageRequest.of(2, 2),
                5
        );

        PageResponse<String> response = PageResponse.from(
                source,
                Function.identity()
        );

        assertEquals(List.of("Fifth"), response.content());
        assertEquals(2, response.page());
        assertEquals(2, response.size());
        assertEquals(5L, response.totalElements());
        assertEquals(3, response.totalPages());
        assertFalse(response.first());
        assertTrue(response.last());
    }

    @Test
    void mapsEmptyFirstPage() {
        Page<String> source = Page.empty(
                PageRequest.of(0, 10)
        );

        PageResponse<String> response = PageResponse.from(
                source,
                Function.identity()
        );

        assertTrue(response.content().isEmpty());
        assertEquals(0, response.page());
        assertEquals(10, response.size());
        assertEquals(0L, response.totalElements());
        assertEquals(0, response.totalPages());
        assertTrue(response.first());
        assertTrue(response.last());
    }

    @Test
    void preservesTotalsForPageBeyondAvailableResults() {
        Page<String> source = new PageImpl<>(
                List.of(),
                PageRequest.of(10, 5),
                12
        );

        PageResponse<String> response = PageResponse.from(
                source,
                Function.identity()
        );

        assertTrue(response.content().isEmpty());
        assertEquals(10, response.page());
        assertEquals(5, response.size());
        assertEquals(12L, response.totalElements());
        assertEquals(3, response.totalPages());
        assertFalse(response.first());
        assertTrue(response.last());
    }

    @Test
    void responseDefensivelyCopiesContent() {
        List<String> original = new ArrayList<>(
                List.of("Original")
        );

        PageResponse<String> response = new PageResponse<>(
                original,
                0,
                10,
                1,
                1,
                true,
                true
        );

        original.add("Later addition");

        assertEquals(
                List.of("Original"),
                response.content()
        );
    }

    @Test
    void responseContentCannotBeModified() {
        Page<String> source = new PageImpl<>(
                List.of("Original"),
                PageRequest.of(0, 10),
                1
        );

        PageResponse<String> response = PageResponse.from(
                source,
                Function.identity()
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> response.content().add("New item")
        );
    }

    private record SourceItem(
            Long id,
            String name
    ) {
    }

    private record ResponseItem(
            Long id,
            String title
    ) {
    }
}