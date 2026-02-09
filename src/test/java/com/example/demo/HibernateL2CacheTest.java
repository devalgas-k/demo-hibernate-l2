package com.example.demo;

import com.example.demo.domain.Article;
import com.example.demo.repository.ArticleRepository;
import jakarta.persistence.EntityManager;
import org.hibernate.Session;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Sql(scripts = "/data/test-data.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
public class HibernateL2CacheTest {

    @Autowired
    private ArticleRepository articleRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private Statistics statistics;

    @BeforeEach
    void setUp() {
        Session session = entityManager.unwrap(Session.class);
        statistics = session.getSessionFactory().getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        
        // Ensure cache is empty at the start of each test
        session.getSessionFactory().getCache().evictAllRegions();
    }

    @Test
    void testL2CacheEfficiencyWithReadWrite() {
        Long articleId = 1L;

        // 1st access: Must go to DB (Miss) in a transaction that commits
        transactionTemplate.execute(status -> {
            System.out.println("--- 1st access (Database expected) ---");
            Article article = articleRepository.findById(articleId).orElseThrow();
            assertThat(statistics.getSecondLevelCacheMissCount()).isEqualTo(1);
            return article;
        });

        // 2nd access: Must come from L2 Cache (Hit) because previous transaction committed
        transactionTemplate.execute(status -> {
            System.out.println("--- 2nd access (L2 Cache expected) ---");
            Article article = articleRepository.findById(articleId).orElseThrow();
            assertThat(statistics.getSecondLevelCacheHitCount()).isEqualTo(1);
            return article;
        });
    }

    @Test
    void testFindAllWithEagerRelationships() {
        // Test the new method with bag relationships loading
        transactionTemplate.execute(status -> {
            System.out.println("--- Test findAllWithEagerRelationships ---");
            List<Article> articles = articleRepository.findAllWithEagerRelationships();
            assertThat(articles).isNotEmpty();
            assertThat(articles.get(0).getCategories()).isNotEmpty();
            return articles;
        });
    }

    @Test
    void testCollectionCacheEfficiency() {
        Long articleId = 1L;

        // 1st access: Load article and its categories
        transactionTemplate.execute(status -> {
            Article article = articleRepository.findById(articleId).orElseThrow();
            int size = article.getCategories().size(); // Force loading
            assertThat(size).isGreaterThan(0);
            return null;
        });

        statistics.clear();

        // 2nd access: Should use collection cache
        transactionTemplate.execute(status -> {
            Article article = articleRepository.findById(articleId).orElseThrow();
            int size = article.getCategories().size(); // Should come from cache
            assertThat(size).isGreaterThan(0);
            return null;
        });

        assertThat(statistics.getSecondLevelCacheHitCount()).isGreaterThanOrEqualTo(1);
        System.out.println("Collection Cache Hit Count: " + statistics.getSecondLevelCacheHitCount());
    }

    @Test
    @Transactional
    void testQueryCacheEfficiency() {
        // 1st access: Query execution (Miss)
        System.out.println("--- 1st query (Database expected) ---");
        articleRepository.findAll();
        // Spring Data JPA's findAll() is not necessarily cached by default without @QueryHints
        // But we can use EntityManager to test Query Cache directly
        
        entityManager.createQuery("from Article")
            .setHint("org.hibernate.cacheable", true)
            .getResultList();
        
        long initialMissCount = statistics.getQueryCacheMissCount();
        assertThat(initialMissCount).isGreaterThanOrEqualTo(1);

        entityManager.clear();
        statistics.clear();

        // 2nd access: Should come from Query Cache (Hit)
        System.out.println("--- 2nd query (Query Cache expected) ---");
        entityManager.createQuery("from Article")
            .setHint("org.hibernate.cacheable", true)
            .getResultList();
        
        assertThat(statistics.getQueryCacheHitCount()).isEqualTo(1);
        System.out.println("Query Cache Hit Count: " + statistics.getQueryCacheHitCount());
    }
}
