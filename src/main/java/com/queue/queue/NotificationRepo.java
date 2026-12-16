package com.queue.queue;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface NotificationRepo extends JpaRepository<Notification,Long> {
 boolean existsByTokenIdAndTypeAndTarget(Long tokenId,String type,String target);
 List<Notification> findTop10ByFacilityIdAndTargetOrderByIdDesc(Long facilityId,String target);
 List<Notification> findTop10ByTokenIdAndTargetOrderByIdDesc(Long tokenId,String target);
}