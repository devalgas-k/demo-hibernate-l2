package com.example.demo.repository;

import com.example.demo.domain.Article;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ArticleRepository extends ArticleRepositoryWithBagRelationships, JpaRepository<Article, Long> {
    
    /**
     * Fetch an article by ID with its categories eagerly loaded in a single optimized pass.
     * Prevents LazyInitializationException and populates L2 cache.
     */
    default Optional<Article> findOneWithEagerRelationships(Long id) {
        return this.fetchBagRelationships(this.findById(id));
    }

    /**
     * Fetch all articles with their categories eagerly loaded.
     * This is significantly more efficient than findAll() because:
     * 1. It avoids the N+1 select problem.
     * 2. It bypasses MultipleBagFetchException by using the BagRelationships pattern.
     * 3. It populates the L2 cache for both entities and collections in bulk.
     */
    default List<Article> findAllWithEagerRelationships() {
        return this.fetchBagRelationships(this.findAll());
    }

    /**
     * Paginated version of findAllWithEagerRelationships.
     */
    default Page<Article> findAllWithEagerRelationships(Pageable pageable) {
        return this.fetchBagRelationships(this.findAll(pageable));
    }
}
