-- V4: Development demonstration catalog
-- Applied only with the demo profile and demo database.
-- The normal database retains V1-V3 reference data only.
--
-- Demo user accounts and loans are provisioned separately.

-- ============================================================
-- 1. BOOK TITLES
-- ============================================================

INSERT INTO BookTitles (
    ISBN,
    Title,
    Authors,
    Publisher,
    PublicationYear,
    Description,
    Active
)
SELECT
    seed.ISBN,
    seed.Title,
    seed.Authors,
    seed.Publisher,
    seed.PublicationYear,
    seed.Description,
    TRUE
FROM (
         VALUES
             (
                 '9780132350884',
                 'Clean Code',
                 'Robert C. Martin',
                 'Prentice Hall',
                 2008,
                 'A practical guide to writing readable and maintainable software.'
             ),
             (
                 '9780451524935',
                 '1984',
                 'George Orwell',
                 'Signet Classics',
                 1961,
                 'A dystopian novel about surveillance, power and individual freedom.'
             ),
             (
                 '9780547928227',
                 'The Hobbit',
                 'J. R. R. Tolkien',
                 'Mariner Books',
                 2012,
                 'Bilbo Baggins joins an unexpected journey across Middle-earth.'
             ),
             (
                 '9780062316097',
                 'Sapiens',
                 'Yuval Noah Harari',
                 'Harper',
                 2015,
                 'An exploration of human history from early societies to modern civilization.'
             ),
             (
                 '9780135957059',
                 'The Pragmatic Programmer',
                 'Andrew Hunt, David Thomas',
                 'Addison-Wesley',
                 2019,
                 'Practical approaches to software development and professional programming.'
             ),
             (
                 '9780441172719',
                 'Dune',
                 'Frank Herbert',
                 'Ace',
                 1990,
                 'A science fiction novel set on the desert planet Arrakis.'
             ),
             (
                 '9780553380163',
                 'A Brief History of Time',
                 'Stephen Hawking',
                 'Bantam',
                 1998,
                 'An introduction to cosmology, black holes and the universe.'
             ),
             (
                 '9780735211292',
                 'Atomic Habits',
                 'James Clear',
                 'Avery',
                 2018,
                 'A guide to building useful habits through small behavioral changes.'
             ),
             (
                 '9780062693662',
                 'Murder on the Orient Express',
                 'Agatha Christie',
                 'William Morrow',
                 2017,
                 'Hercule Poirot investigates a murder aboard a stranded train.'
             ),
             (
                 '9780399590504',
                 'Educated',
                 'Tara Westover',
                 'Random House',
                 2018,
                 'A memoir about education, family and personal independence.'
             )
     ) AS seed(
               ISBN,
               Title,
               Authors,
               Publisher,
               PublicationYear,
               Description
    )
WHERE NOT EXISTS (
    SELECT 1
    FROM BookTitles existing
    WHERE existing.ISBN = seed.ISBN
);

-- ============================================================
-- 2. PRIMARY CATEGORIES
-- ============================================================

INSERT INTO BookCategories (
    BookTitleId,
    CategoryId,
    IsPrimary
)
SELECT
    title.Id,
    category.Id,
    TRUE
FROM (
         VALUES
             ('9780132350884', 'TECHNOLOGY_COMPUTING'),
             ('9780451524935', 'FICTION'),
             ('9780547928227', 'SCI_FI_FANTASY'),
             ('9780062316097', 'HISTORY'),
             ('9780135957059', 'TECHNOLOGY_COMPUTING'),
             ('9780441172719', 'SCI_FI_FANTASY'),
             ('9780553380163', 'SCIENCE'),
             ('9780735211292', 'BUSINESS_ECONOMICS'),
             ('9780062693662', 'MYSTERY_THRILLER'),
             ('9780399590504', 'BIOGRAPHY_MEMOIR')
     ) AS seed(ISBN, CategoryCode)
         JOIN BookTitles title
              ON title.ISBN = seed.ISBN
         JOIN Categories category
              ON category.Code = seed.CategoryCode
    ON CONFLICT (BookTitleId, CategoryId) DO NOTHING;

-- ============================================================
-- 3. PHYSICAL COPIES
-- ============================================================

INSERT INTO BookCopies (
    BookTitleId,
    InventoryCode,
    CopyCondition,
    Status,
    AcquiredAt
)
SELECT
    title.Id,
    seed.InventoryCode,
    seed.CopyCondition,
    seed.Status,
    seed.AcquiredAt
FROM (
         VALUES
             ('9780132350884', 'DEMO-001', 'GOOD', 'AVAILABLE', DATE '2025-02-10'),
             ('9780132350884', 'DEMO-002', 'FAIR', 'AVAILABLE', DATE '2025-02-10'),

             ('9780451524935', 'DEMO-003', 'GOOD', 'AVAILABLE', DATE '2024-09-15'),
             ('9780451524935', 'DEMO-004', 'POOR', 'MAINTENANCE', DATE '2024-09-15'),

             ('9780547928227', 'DEMO-005', 'NEW', 'AVAILABLE', DATE '2026-03-20'),
             ('9780547928227', 'DEMO-006', 'GOOD', 'AVAILABLE', DATE '2025-06-11'),

             ('9780062316097', 'DEMO-007', 'GOOD', 'AVAILABLE', DATE '2025-01-08'),
             ('9780062316097', 'DEMO-008', 'FAIR', 'AVAILABLE', DATE '2024-11-18'),

             ('9780135957059', 'DEMO-009', 'NEW', 'AVAILABLE', DATE '2026-05-04'),
             ('9780135957059', 'DEMO-010', 'GOOD', 'AVAILABLE', DATE '2025-08-22'),

             ('9780441172719', 'DEMO-011', 'GOOD', 'AVAILABLE', DATE '2025-03-12'),
             ('9780441172719', 'DEMO-012', 'FAIR', 'AVAILABLE', DATE '2024-07-09'),

             ('9780553380163', 'DEMO-013', 'GOOD', 'AVAILABLE', DATE '2025-10-14'),
             ('9780553380163', 'DEMO-014', 'DAMAGED', 'MAINTENANCE', DATE '2024-05-21'),

             ('9780735211292', 'DEMO-015', 'NEW', 'AVAILABLE', DATE '2026-06-01'),
             ('9780735211292', 'DEMO-016', 'GOOD', 'AVAILABLE', DATE '2025-04-17'),

             ('9780062693662', 'DEMO-017', 'GOOD', 'AVAILABLE', DATE '2025-07-25'),
             ('9780062693662', 'DEMO-018', 'FAIR', 'AVAILABLE', DATE '2024-12-03'),

             ('9780399590504', 'DEMO-019', 'NEW', 'AVAILABLE', DATE '2026-02-16'),
             ('9780399590504', 'DEMO-020', 'GOOD', 'AVAILABLE', DATE '2025-09-08')
     ) AS seed(
               ISBN,
               InventoryCode,
               CopyCondition,
               Status,
               AcquiredAt
    )
         JOIN BookTitles title
              ON title.ISBN = seed.ISBN
    ON CONFLICT (InventoryCode) DO NOTHING;

-- ============================================================
-- END OF DEMO CATALOG SEED
-- ============================================================
