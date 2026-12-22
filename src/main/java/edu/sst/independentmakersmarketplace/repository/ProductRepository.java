package edu.sst.independentmakersmarketplace.repository;

import edu.sst.independentmakersmarketplace.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    @Query("SELECT DISTINCT p FROM Product p JOIN p.tags t WHERE LOWER(t) = LOWER(:tag)")
    List<Product> findDistinctByTag(@Param("tag") String tag);

    List<Product> findByOwner_Id(Long ownerId);
}
