package com.meal.file.repository;

import com.meal.file.entity.FileMgmt;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FileMgmtRepository extends MongoRepository<FileMgmt, String> {
    Optional<FileMgmt> findByIdAndOwnerId(String id, String ownerId);
}
