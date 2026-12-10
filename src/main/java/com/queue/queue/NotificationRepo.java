package com.queue.queue;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface NotificationRepo extends JpaRepository<Notification,Long> {
 boolean existsByTokenId(Long tokenId);
 List<Notification> findTop10ByFacilityIdOrderByIdDesc(Long facilityId);
}
