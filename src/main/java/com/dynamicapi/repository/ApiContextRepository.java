package com.dynamicapi.repository;

import com.dynamicapi.model.ApiContext;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface ApiContextRepository extends MongoRepository<ApiContext, String> {
    Optional<ApiContext> findByContextPath(String contextPath);
}
