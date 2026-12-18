package hr.algebra.librarylendingsystem.repository;

import hr.algebra.librarylendingsystem.domain.BookTitle;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BookTitleRepository
        extends JpaRepository<BookTitle, Long>,
        JpaSpecificationExecutor<BookTitle> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT title
            FROM BookTitle title
            WHERE title.id = :titleId
            """)
    Optional<BookTitle> findByIdForUpdate(
            @Param("titleId") Long titleId
    );

    @Query(value = """
            SELECT EXISTS (
                SELECT 1
                FROM bookcopies
                WHERE booktitleid = :titleId
            )
            """, nativeQuery = true)
    boolean existsPhysicalCopies(
            @Param("titleId") Long titleId
    );

    @Query(value = """
            SELECT EXISTS (
                SELECT 1
                FROM reservations
                WHERE booktitleid = :titleId
            )
            """, nativeQuery = true)
    boolean existsReservationHistory(
            @Param("titleId") Long titleId
    );

    @Query(value = """
            SELECT EXISTS (
                SELECT 1
                FROM reservations
                WHERE booktitleid = :titleId
                  AND status IN ('WAITING', 'ALLOCATED')
            )
            """, nativeQuery = true)
    boolean existsActiveReservations(
            @Param("titleId") Long titleId
    );

    @Query(value = """
            SELECT EXISTS (
                SELECT 1
                FROM loans l
                JOIN bookcopies c
                    ON c.id = l.bookcopyid
                WHERE c.booktitleid = :titleId
                  AND l.returnedat IS NULL
            )
            """, nativeQuery = true)
    boolean existsActiveLoans(
            @Param("titleId") Long titleId
    );

    @Query(value = """
            SELECT EXISTS (
                SELECT 1
                FROM bookcopies
                WHERE booktitleid = :titleId
                  AND status IN ('ON_LOAN', 'ON_HOLD')
            )
            """, nativeQuery = true)
    boolean existsCopiesInCirculation(
            @Param("titleId") Long titleId
    );

    @Query(value = """
            WITH input_title AS (
                SELECT BTRIM(
                    REGEXP_REPLACE(
                        TRANSLATE(
                            LOWER(CAST(:suggestedTitle AS TEXT)),
                            'čćđšž',
                            'ccdsz'
                        ),
                        '[^[:alnum:]]+',
                        ' ',
                        'g'
                    )
                ) AS normalized_title
            ),
            normalized_titles AS (
                SELECT
                    id,
                    title,
                    authors,
                    isbn,
                    BTRIM(
                        REGEXP_REPLACE(
                            TRANSLATE(
                                LOWER(title),
                                'čćđšž',
                                'ccdsz'
                            ),
                            '[^[:alnum:]]+',
                            ' ',
                            'g'
                        )
                    ) AS normalized_title
                FROM booktitles
            ),
            ranked_titles AS (
                SELECT
                    t.id,
                    t.title,
                    t.authors,
                    t.isbn,
                    t.normalized_title = i.normalized_title
                        AS exact_match,
                    (
                        SELECT COUNT(DISTINCT word)
                        FROM UNNEST(
                            STRING_TO_ARRAY(
                                t.normalized_title,
                                ' '
                            )
                        ) AS words(word)
                        WHERE word = ANY(
                            STRING_TO_ARRAY(
                                i.normalized_title,
                                ' '
                            )
                        )
                    ) AS shared_words
                FROM normalized_titles t
                CROSS JOIN input_title i
                WHERE i.normalized_title <> ''
                  AND t.normalized_title <> ''
            )
            SELECT
                id AS "titleId",
                title AS title,
                authors AS authors,
                isbn AS isbn
            FROM ranked_titles
            WHERE shared_words > 0
            ORDER BY
                exact_match DESC,
                shared_words DESC,
                id ASC
            LIMIT :candidateLimit
            """, nativeQuery = true)
    List<AiCatalogCandidateView> findAiCatalogCandidates(
            @Param("suggestedTitle") String suggestedTitle,
            @Param("candidateLimit") int candidateLimit
    );

    interface AiCatalogCandidateView {

        Long getTitleId();

        String getTitle();

        String getAuthors();

        String getIsbn();
    }
}
