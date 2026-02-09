DELETE FROM rel_article__category;
DELETE FROM article;
DELETE FROM category;

-- Insertion de catégories
INSERT INTO category (id, name) VALUES (1, 'Technologie');
INSERT INTO category (id, name) VALUES (2, 'Java');
INSERT INTO category (id, name) VALUES (3, 'Spring Boot');
INSERT INTO category (id, name) VALUES (4, 'Hibernate');

-- Insertion d'articles
INSERT INTO article (id, title) VALUES (1, 'Le Cache L2 Hibernate');
INSERT INTO article (id, title) VALUES (2, 'Optimisation JPA');
INSERT INTO article (id, title) VALUES (3, 'Virtual Threads en Java 21');
INSERT INTO article (id, title) VALUES (4, 'Spring Boot 3.4 quoi de neuf');

-- Relations Article-Category
INSERT INTO rel_article__category (article_id, category_id) VALUES (1, 1);
INSERT INTO rel_article__category (article_id, category_id) VALUES (1, 4);
INSERT INTO rel_article__category (article_id, category_id) VALUES (2, 4);
INSERT INTO rel_article__category (article_id, category_id) VALUES (3, 2);
INSERT INTO rel_article__category (article_id, category_id) VALUES (4, 1);
INSERT INTO rel_article__category (article_id, category_id) VALUES (4, 3);
