package edu.sst.homerepairservicehub.repository;

import edu.sst.homerepairservicehub.entity.RepairRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RepairRequestRepository extends JpaRepository<RepairRequest, Long> {

    @Query("SELECT DISTINCT r FROM RepairRequest r JOIN r.tags t WHERE LOWER(t) = LOWER(:tag)")
    List<RepairRequest> findDistinctByTag(@Param("tag") String tag);

    List<RepairRequest> findByOwner_Id(Long ownerId);
}
