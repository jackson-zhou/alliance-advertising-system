package com.admanager.repository;

import com.admanager.entity.Notes;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 注意事项Repository
 */
@Repository
public interface NotesRepository extends JpaRepository<Notes, Long> {
    
    /**
     * 根据实体类型和实体ID查找注意事项
     */
    @Query("SELECT n FROM Notes n WHERE n.entityType = :entityType AND n.entityId = :entityId")
    Optional<Notes> findByEntityTypeAndEntityId(@Param("entityType") String entityType, @Param("entityId") Long entityId);
    
    /**
     * 删除指定实体类型的注意事项
     */
    void deleteByEntityTypeAndEntityId(String entityType, Long entityId);
}
